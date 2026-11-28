package com.benim.kanalkocu.veri

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.URL

/** Kapak resmi yardımcıları: videodan kare alma, YouTube'a uygun JPEG hazırlama */
object Kapak {
    /** "00:01", "0:01.5", "1.5s", "1 sn" gibi metinden milisaniye */
    fun sureOku(m: String?): Long? {
        if (m.isNullOrBlank()) return null
        Regex("(\\d{1,2}):(\\d{1,2})(?::(\\d{1,2}))?(?:[.,](\\d+))?").find(m)?.let { r ->
            val g = r.groupValues
            val sn = if (g[3].isNotEmpty()) g[1].toLong() * 3600 + g[2].toLong() * 60 + g[3].toLong() else g[1].toLong() * 60 + g[2].toLong()
            val kesir = g[4].takeIf { it.isNotEmpty() }?.let { ("0.$it").toDouble() } ?: 0.0
            return ((sn + kesir) * 1000).toLong()
        }
        Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:s|sn|sec|saniye)", RegexOption.IGNORE_CASE).find(m)?.let { return (it.groupValues[1].replace(',', '.').toDouble() * 1000).toLong() }
        return null
    }

    fun sureYaz(ms: Long) = "%d:%02d.%d".format(ms / 60000, (ms / 1000) % 60, (ms % 1000) / 100)

    /** Videonun süresi (ms) */
    fun videoSuresi(c: Context, u: Uri): Long = try {
        val r = MediaMetadataRetriever(); r.setDataSource(c, u)
        (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0).also { r.release() }
    } catch (_: Exception) { 0 }

    /** Videodan belirtilen andaki kare */
    suspend fun kareAl(c: Context, u: Uri, ms: Long): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val r = MediaMetadataRetriever(); r.setDataSource(c, u)
            val b = r.getFrameAtTime(ms * 1000, MediaMetadataRetriever.OPTION_CLOSEST) ?: r.getFrameAtTime(ms * 1000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            r.release(); b
        } catch (_: Exception) { null }
    }

    /** YouTube kapağı: uzun kenar en fazla 1280 px, JPEG, 2 MB altı */
    fun jpeg(b: Bitmap): ByteArray {
        val o = 1280f / maxOf(b.width, b.height)
        val k = if (o < 1) Bitmap.createScaledBitmap(b, (b.width * o).toInt(), (b.height * o).toInt(), true) else b
        var q = 92
        while (true) {
            val s = ByteArrayOutputStream(); k.compress(Bitmap.CompressFormat.JPEG, q, s)
            if (s.size() < 1_900_000 || q <= 50) return s.toByteArray()
            q -= 10
        }
    }

    fun jpeg(veri: ByteArray): ByteArray = BitmapFactory.decodeByteArray(veri, 0, veri.size)?.let { jpeg(it) } ?: veri

    /** Yapay zekâya referans olarak verilecek küçük kopya (mime, base64) */
    fun referans(b: Bitmap): Pair<String, String> {
        val o = 1024f / maxOf(b.width, b.height)
        val k = if (o < 1) Bitmap.createScaledBitmap(b, (b.width * o).toInt(), (b.height * o).toInt(), true) else b
        val s = ByteArrayOutputStream(); k.compress(Bitmap.CompressFormat.JPEG, 88, s)
        return "image/jpeg" to android.util.Base64.encodeToString(s.toByteArray(), android.util.Base64.NO_WRAP)
    }

    /** İnternetten resim (mevcut YouTube kapağı) */
    suspend fun indir(adres: String): Bitmap? = withContext(Dispatchers.IO) {
        try { URL(adres).openStream().use { BitmapFactory.decodeStream(it) } } catch (_: Exception) { null }
    }

    fun dosyaya(c: Context, ad: String, veri: ByteArray): File = File(c.filesDir, ad).apply { writeBytes(veri) }
}
