package com.benim.kanalkocu.veri

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * Uzun videodan YouTube Shorts klibi keser: en fazla 30 sn, 1080x1920 dikey.
 * İstenirse kapak resmi klibin ilk karesi olarak (yarım saniye) eklenir.
 * Sonuç galeriye (Movies/KanalKocu) kaydedilir; dönen Uri YouTube uygulamasına paylaşılabilir.
 */
@UnstableApi
object ShortsKes {
    const val EN_UZUN_MS = 30_000L
    private const val KAPAK_MS = 500L

    data class Sonuc(val uri: Uri, val kapakEklendi: Boolean)

    suspend fun yap(c: Context, kaynak: Uri, basMs: Long, sureMs: Long, kirp: Boolean, kapak: File?, ilerleme: (Int) -> Unit): Sonuc {
        val sure = sureMs.coerceIn(1_000L, EN_UZUN_MS)
        val gecici = File(c.cacheDir, "short_klip.mp4")
        var kapakli = kapak != null && kapak.exists()
        var tamam = kesIc(c, kaynak, basMs, sure, kirp, if (kapakli) kapak else null, gecici, ilerleme)
        // Kapaklı birleştirme bu cihazda olmazsa kapaksız dene
        if (!tamam && kapakli) { kapakli = false; tamam = kesIc(c, kaynak, basMs, sure, kirp, null, gecici, ilerleme) }
        if (!tamam) throw ApiHata("genel", "Klip hazırlanamadı")
        val u = galeriyeKaydet(c, gecici)
        gecici.delete()
        return Sonuc(u, kapakli)
    }

    private suspend fun kesIc(c: Context, kaynak: Uri, basMs: Long, sureMs: Long, kirp: Boolean, kapak: File?, cikti: File, ilerleme: (Int) -> Unit): Boolean =
        withContext(Dispatchers.Main) {
            cikti.delete()
            suspendCancellableCoroutine { dev ->
                val sunum = Presentation.createForWidthAndHeight(1080, 1920,
                    if (kirp) Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP else Presentation.LAYOUT_SCALE_TO_FIT)
                val efekt = Effects(emptyList(), listOf(sunum))
                val video = EditedMediaItem.Builder(
                    MediaItem.Builder().setUri(kaynak).setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder().setStartPositionMs(basMs).setEndPositionMs(basMs + sureMs).build()
                    ).build()
                ).setEffects(efekt).build()
                val ogeler = ArrayList<EditedMediaItem>()
                if (kapak != null) {
                    ogeler.add(EditedMediaItem.Builder(MediaItem.Builder().setUri(Uri.fromFile(kapak)).setImageDurationMs(KAPAK_MS).build())
                        .setFrameRate(30).setEffects(efekt).build())
                }
                ogeler.add(video)
                val bilesim = Composition.Builder(EditedMediaItemSequence(ogeler))
                    .experimentalSetForceAudioTrack(kapak != null).build()
                val t = Transformer.Builder(c)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setEncoderFactory(DefaultEncoderFactory.Builder(c).setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(8_000_000).build()).build())
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (dev.isActive) dev.resume(cikti.length() > 0) }
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { if (dev.isActive) dev.resume(false) }
                    }).build()
                try { t.start(bilesim, cikti.absolutePath) } catch (_: Exception) { if (dev.isActive) dev.resume(false); return@suspendCancellableCoroutine }
                dev.invokeOnCancellation { try { t.cancel() } catch (_: Exception) {} }
                MainScope().launch {
                    val h = ProgressHolder()
                    while (dev.isActive) {
                        if (t.getProgress(h) == Transformer.PROGRESS_STATE_AVAILABLE) ilerleme(h.progress)
                        delay(400)
                    }
                }
            }
        }

    private suspend fun galeriyeKaydet(c: Context, f: File): Uri = withContext(Dispatchers.IO) {
        val ad = "short_" + System.currentTimeMillis() + ".mp4"
        val cv = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, ad)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= 29) { put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/KanalKocu"); put(MediaStore.Video.Media.IS_PENDING, 1) }
        }
        val tablo = if (Build.VERSION.SDK_INT >= 29) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val u = c.contentResolver.insert(tablo, cv) ?: throw ApiHata("genel", "Galeriye kaydedilemedi")
        c.contentResolver.openOutputStream(u)?.use { o -> f.inputStream().use { it.copyTo(o) } } ?: throw ApiHata("genel", "Galeriye kaydedilemedi")
        if (Build.VERSION.SDK_INT >= 29) c.contentResolver.update(u, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
        u
    }
}
