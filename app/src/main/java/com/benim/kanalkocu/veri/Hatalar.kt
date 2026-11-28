package com.benim.kanalkocu.veri

import android.content.Context
import com.benim.kanalkocu.R

/** Hata kodunu kullanıcının anlayacağı metne çevirir (Gemini/Google ayrıntısı eklenir). */
fun hataMetni(c: Context, e: Throwable): String {
    if (e !is ApiHata) return c.getString(R.string.h_genel) + (e.message?.let { " ($it)" } ?: "")
    val id = when (e.kod) {
        "anahtarYok" -> R.string.h_anahtarYok
        "keyInvalid", "badRequest", "API_KEY_INVALID" -> R.string.h_anahtarGecersiz
        "accessNotConfigured", "SERVICE_DISABLED" -> R.string.h_apiKapali
        "quotaExceeded", "dailyLimitExceeded" -> R.string.h_kota
        "ag" -> R.string.h_ag
        "yetki" -> R.string.h_yetki
        "aiYok" -> R.string.h_aiYok
        "aiHata" -> R.string.h_ai
        "aiKota" -> R.string.h_aiKota
        "bulunamadi" -> R.string.h_bulunamadi
        "forbidden", "PERMISSION_DENIED" -> R.string.h_yasak
        "ipRefererBlocked", "API_KEY_ANDROID_APP_BLOCKED", "API_KEY_HTTP_REFERRER_BLOCKED", "API_KEY_IP_ADDRESS_BLOCKED", "API_KEY_IOS_APP_BLOCKED" -> R.string.h_kisit
        "API_KEY_SERVICE_BLOCKED" -> R.string.h_kisitApi
        "commentsDisabled" -> R.string.h_yorumKapali
        "igJeton" -> R.string.h_igJeton
        "igHata" -> R.string.h_igHata
        "igBagliDegil", "ttBagliDegil" -> R.string.h_sosyalBagliDegil
        "ttJeton" -> R.string.h_ttJeton
        "ttHata" -> R.string.h_ttHata
        "ttAnahtarYok" -> R.string.h_ttAnahtarYok
        "aiResimKota" -> R.string.h_aiResimKota
        "kapakIzin" -> R.string.h_kapakIzin
        else -> 0
    }
    if (id == 0) return c.getString(R.string.h_genel) + (e.message?.takeIf { it != e.kod }?.let { " (${it.take(180)})" } ?: "")
    val ek = if (e.kod in listOf("forbidden", "PERMISSION_DENIED", "aiHata", "aiKota", "igHata", "ttHata", "aiResimKota") && !e.message.isNullOrBlank() && e.message != e.kod) " — " + e.message!!.take(200) else ""
    return c.getString(id) + ek
}

/** Google girişi hataları */
fun googleHataMetni(c: Context, m: String): String = when {
    Regex("kod:10\\b").containsMatchIn(m) -> c.getString(R.string.g_hata10)
    Regex("kod:16\\b|iptal|kod:12501").containsMatchIn(m) -> c.getString(R.string.g_iptal)
    Regex("kod:7\\b").containsMatchIn(m) -> c.getString(R.string.h_ag)
    m.contains("izin_gerekli") -> c.getString(R.string.g_izin)
    else -> c.getString(R.string.g_genel) + " ($m)"
}

/** Ayarlara yönlendirme gerektiren hatalar */
fun ayarGerekir(e: Throwable) = e is ApiHata && e.kod in listOf("anahtarYok", "keyInvalid", "badRequest", "accessNotConfigured", "SERVICE_DISABLED", "aiYok",
    "API_KEY_INVALID", "ipRefererBlocked", "API_KEY_ANDROID_APP_BLOCKED", "API_KEY_SERVICE_BLOCKED", "forbidden", "PERMISSION_DENIED")
