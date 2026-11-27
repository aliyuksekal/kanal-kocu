package com.benim.kanalkocu.veri

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

/** Uygulama dili (Android'in uygulamaya özel dil ayarı) */
object Dil {
    val DILLER = listOf("tr" to "Türkçe", "en" to "English", "ru" to "Русский", "uz" to "Oʻzbekcha", "zh" to "中文", "ko" to "한국어")
    fun kod(): String {
        val l = AppCompatDelegate.getApplicationLocales()
        val k = if (!l.isEmpty) l[0]?.language ?: "" else Locale.getDefault().language
        return if (DILLER.any { it.first == k }) k else "en"
    }
    fun secili(): String { val l = AppCompatDelegate.getApplicationLocales(); return if (l.isEmpty) "" else l[0]?.language ?: "" }
    fun ayarla(kod: String) = AppCompatDelegate.setApplicationLocales(if (kod.isBlank()) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(kod))
    fun yerel(): Locale = Locale.forLanguageTag(kod())
}
