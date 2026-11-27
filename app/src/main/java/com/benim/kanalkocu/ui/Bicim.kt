package com.benim.kanalkocu.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.icu.text.CompactDecimalFormat
import android.icu.text.RelativeDateTimeFormatter
import android.net.Uri
import com.benim.kanalkocu.veri.Dil
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.roundToInt

/** Sayı, tarih ve süre biçimleri (uygulama diline göre) */
object Bicim {
    fun kisa(n: Number?): String {
        if (n == null) return "—"
        return try { CompactDecimalFormat.getInstance(Dil.yerel(), CompactDecimalFormat.CompactStyle.SHORT).apply { maximumFractionDigits = 1 }.format(n.toDouble()) }
        catch (_: Exception) { n.toLong().toString() }
    }
    fun tam(n: Number): String = NumberFormat.getInstance(Dil.yerel()).format(n.toDouble().roundToInt())
    fun yuzde(x: Double, h: Int = 0) = "%.${h}f%%".format(Dil.yerel(), x * 100)
    fun sure(sn: Int): String { val s = sn / 3600; val d = sn % 3600 / 60; val n = sn % 60; return if (s > 0) "%d:%02d:%02d".format(s, d, n) else "%d:%02d".format(d, n) }
    fun saat(h: Int) = "%02d:00".format(h)
    fun goreli(ms: Long): String {
        val f = try { RelativeDateTimeFormatter.getInstance(Dil.yerel()) } catch (_: Exception) { return "" }
        val sn = (System.currentTimeMillis() - ms) / 1000.0; val a = abs(sn)
        val (sayi, birim) = when {
            a < 3600 -> maxOf(1.0, a / 60) to RelativeDateTimeFormatter.RelativeUnit.MINUTES
            a < 86400 -> a / 3600 to RelativeDateTimeFormatter.RelativeUnit.HOURS
            a < 86400 * 30 -> a / 86400 to RelativeDateTimeFormatter.RelativeUnit.DAYS
            a < 86400 * 365 -> a / 86400 / 30 to RelativeDateTimeFormatter.RelativeUnit.MONTHS
            else -> a / 86400 / 365 to RelativeDateTimeFormatter.RelativeUnit.YEARS
        }
        return f.format(sayi.roundToInt().toDouble(), if (sn >= 0) RelativeDateTimeFormatter.Direction.LAST else RelativeDateTimeFormatter.Direction.NEXT, birim)
    }
    fun boyut(b: Long) = if (b <= 0) "—" else if (b > 1e9) "%.2f GB".format(b / 1e9) else "%.1f MB".format(b / 1e6)
    fun bayrak(kod: String) = if (kod.length == 2) kod.uppercase().map { String(Character.toChars(127397 + it.code)) }.joinToString("") else ""
    fun ulke(kod: String): String = try { java.util.Locale("", kod).getDisplayCountry(Dil.yerel()).ifBlank { kod } } catch (_: Exception) { kod }
}

fun kopyala(c: Context, metin: String) {
    c.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("Kanal Koçu", metin))
}

fun disariAc(c: Context, adres: String) {
    try { c.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adres)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
}
