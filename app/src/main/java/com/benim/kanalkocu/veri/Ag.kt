package com.benim.kanalkocu.veri

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.benim.kanalkocu.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

class Yanit(val durum: Int, val metin: String, val basliklar: Map<String, List<String>> = emptyMap()) {
    fun baslik(ad: String) = basliklar.entries.firstOrNull { it.key.equals(ad, true) }?.value?.firstOrNull()
}

/** Hatalar: kod, uygun mesajı seçmek için kullanılır (Hatalar.kt). */
class ApiHata(val kod: String, mesaj: String? = null, val durum: Int = 0) : Exception(mesaj ?: kod)

object Ag {
    @Volatile var paket = ""
    @Volatile var imza = ""

    /** Anahtar "Android uygulaması" ile kısıtlıysa Google bu iki başlığa bakar. */
    fun hazirla(c: Context) {
        if (imza.isNotEmpty()) return
        try {
            paket = c.packageName
            val pm = c.packageManager
            @Suppress("DEPRECATION")
            val imzalar = if (Build.VERSION.SDK_INT >= 28)
                pm.getPackageInfo(paket, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners
            else pm.getPackageInfo(paket, PackageManager.GET_SIGNATURES).signatures
            val d = MessageDigest.getInstance("SHA-1").digest(imzalar!![0].toByteArray())
            imza = d.joinToString("") { "%02X".format(it) }
        } catch (_: Exception) {
        }
    }

    fun k(s: String): String = URLEncoder.encode(s, "UTF-8")
    fun sorgu(p: Map<String, Any?>) = p.filterValues { it != null && it.toString().isNotEmpty() }.entries.joinToString("&") { k(it.key) + "=" + k(it.value.toString()) }

    fun oku(i: InputStream?): String {
        if (i == null) return ""
        val b = ByteArrayOutputStream(); val t = ByteArray(16384); var top = 0
        i.use { while (true) { val n = it.read(t); if (n <= 0 || top > 8_000_000) break; b.write(t, 0, n); top += n } }
        return b.toString("UTF-8")
    }

    /** Bayt gövdeli istek (resim yükleme) */
    suspend fun istekBayt(adres: String, basliklar: Map<String, String>, govde: ByteArray): Yanit = withContext(Dispatchers.IO) {
        try {
            val c = URL(adres).openConnection() as HttpURLConnection
            c.connectTimeout = 20000; c.readTimeout = 120000; c.requestMethod = "POST"; c.doOutput = true
            c.setRequestProperty("User-Agent", "KanalKocu/" + BuildConfig.VERSION_NAME + " (Android)")
            if (imza.isNotEmpty()) { c.setRequestProperty("X-Android-Package", paket); c.setRequestProperty("X-Android-Cert", imza) }
            basliklar.forEach { (a, v) -> c.setRequestProperty(a, v) }
            c.setFixedLengthStreamingMode(govde.size)
            c.outputStream.use { it.write(govde) }
            val d = c.responseCode
            val m = oku(if (d >= 400) c.errorStream else c.inputStream)
            c.disconnect(); Yanit(d, m)
        } catch (e: Exception) { Yanit(0, e.message ?: "ağ hatası") }
    }

    suspend fun istek(yontem: String, adres: String, basliklar: Map<String, String> = emptyMap(), govde: String? = null, zamanAsimi: Int = 90000): Yanit = withContext(Dispatchers.IO) {
        try {
            val c = URL(adres).openConnection() as HttpURLConnection
            c.connectTimeout = 20000; c.readTimeout = zamanAsimi
            c.requestMethod = yontem
            c.setRequestProperty("User-Agent", "KanalKocu/" + BuildConfig.VERSION_NAME + " (Android)")
            if (c.url.host.endsWith("googleapis.com") && imza.isNotEmpty()) {
                c.setRequestProperty("X-Android-Package", paket); c.setRequestProperty("X-Android-Cert", imza)
            }
            basliklar.forEach { (a, v) -> c.setRequestProperty(a, v) }
            if (govde != null) {
                c.doOutput = true
                c.outputStream.use { it.write(govde.toByteArray()) }
            }
            val d = c.responseCode
            val m = oku(if (d >= 400) c.errorStream else c.inputStream)
            val h = c.headerFields.filterKeys { it != null }
            c.disconnect()
            Yanit(d, m, h)
        } catch (e: Exception) {
            Yanit(0, e.message ?: "ağ hatası")
        }
    }
}
