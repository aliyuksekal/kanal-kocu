package com.benim.kanalkocu.veri

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

/**
 * Yapay zekâ analizi için videonun küçük bir kopyasını yapar (kısa kenar 480 px, düşük bit hızı).
 * Orijinal dosyaya dokunulmaz; YouTube / Instagram / TikTok'a orijinali gönderilir.
 */
@UnstableApi
object Kucult {
    /** Bu boyutun altındaki videolar olduğu gibi gönderilir */
    const val SINIR = 8L * 1024 * 1024
    /** Bu boyutun altındaki videolar yüklenmeden doğrudan istekte gönderilir (Gemini istek sınırı 20 MB, base64 dahil) */
    const val DOGRUDAN = 12L * 1024 * 1024

    fun boyut(c: Context, u: Uri): Long = try { c.contentResolver.openAssetFileDescriptor(u, "r")?.use { it.length } ?: -1 } catch (_: Exception) { -1 }

    /** Video dikey mi (dönüş bilgisi dahil) */
    private fun dikey(c: Context, u: Uri): Boolean = try {
        val m = android.media.MediaMetadataRetriever(); m.setDataSource(c, u)
        val w = m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val h = m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val d = m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        m.release()
        if (d == 90 || d == 270) w > h else h > w
    } catch (_: Exception) { true }

    /** Küçültülmüş dosya; başarısız olursa null (o zaman orijinal kullanılır) */
    suspend fun yap(c: Context, u: Uri, ilerleme: (Int) -> Unit): File? = withContext(Dispatchers.Main) {
        val cikti = File(c.cacheDir, "analiz_kucuk.mp4").apply { delete() }
        val sonuc = suspendCancellableCoroutine<Boolean> { dev ->
            val t = Transformer.Builder(c)
                .setVideoMimeType(MimeTypes.VIDEO_H264)
                .setEncoderFactory(DefaultEncoderFactory.Builder(c).setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(900_000).build()).build())
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) { if (dev.isActive) dev.resume(true) }
                    override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) { if (dev.isActive) dev.resume(false) }
                }).build()
            val oge = EditedMediaItem.Builder(MediaItem.fromUri(u))
                .setEffects(Effects(emptyList(), listOf(if (dikey(c, u)) Presentation.createForWidthAndHeight(480, 854, Presentation.LAYOUT_SCALE_TO_FIT)
                    else Presentation.createForWidthAndHeight(854, 480, Presentation.LAYOUT_SCALE_TO_FIT))))
                .build()
            try { t.start(oge, cikti.absolutePath) } catch (_: Exception) { if (dev.isActive) dev.resume(false); return@suspendCancellableCoroutine }
            dev.invokeOnCancellation { try { t.cancel() } catch (_: Exception) {} }
            // İlerleme
            kotlinx.coroutines.MainScope().launch {
                val h = ProgressHolder()
                while (dev.isActive) {
                    if (t.getProgress(h) == Transformer.PROGRESS_STATE_AVAILABLE) ilerleme(h.progress)
                    delay(400)
                }
            }
        }
        if (sonuc && cikti.length() > 0) cikti else { cikti.delete(); null }
    }
}
