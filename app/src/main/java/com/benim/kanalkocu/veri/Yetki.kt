package com.benim.kanalkocu.veri

import android.accounts.Account
import android.app.PendingIntent
import android.content.Context
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.AuthorizationResult
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/** Google hesabı izni (YouTube okuma, Analytics, video bilgisi yazma). Her Gmail hesabı için ayrı jeton tutulur. */
object Yetki {
    val KAPSAM = listOf(
        Scope("https://www.googleapis.com/auth/youtube.readonly"),
        Scope("https://www.googleapis.com/auth/yt-analytics.readonly"),
        Scope("https://www.googleapis.com/auth/youtube.force-ssl")
    )
    private val jetonlar = HashMap<String, Pair<String, Long>>()
    private val kilit = Mutex()

    /** Ekran açıkken izin penceresini gösteren işlev (AnaEkran kurar). */
    var pencere: (suspend (PendingIntent) -> AuthorizationResult?)? = null

    /** Telefondaki Google hesaplarından birini seçtirir (AnaEkran kurar). Gmail adresini döner. */
    var hesapSecici: (suspend () -> String?)? = null

    fun unut() { jetonlar.clear() }

    /** Etkin hesabın Gmail adresi; etkin hesap Google'a bağlı değilse bağlı herhangi bir hesabınki (genel veriler için). */
    fun eposta(): String {
        val a = Hesaplar.aktif()
        if (a != null && a.platform == "yt" && (a.eposta.isNotBlank() || Ayar.googleBagli)) return a.eposta
        return Hesaplar.liste().firstOrNull { it.platform == "yt" && it.eposta.isNotBlank() }?.eposta ?: ""
    }

    /** Herhangi bir Google bağlantısı var mı */
    fun varMi() = Ayar.googleBagli || Hesaplar.liste().any { it.platform == "yt" && it.eposta.isNotBlank() }

    /** Erişim jetonu. sor=true ise gerekirse izin penceresi açılır. */
    suspend fun al(c: Context, sor: Boolean = false, hesap: String = eposta()): String = kilit.withLock {
        jetonlar[hesap]?.let { if (System.currentTimeMillis() - it.second < 45 * 60_000) return it.first }
        val b = AuthorizationRequest.builder().setRequestedScopes(KAPSAM)
        if (hesap.isNotBlank()) b.setAccount(Account(hesap, "com.google"))
        val sonuc = try {
            Identity.getAuthorizationClient(c).authorize(b.build()).await()
        } catch (e: ApiException) {
            throw ApiHata("yetki", "kod:" + e.statusCode + " " + e.message)
        } catch (e: Exception) {
            throw ApiHata("yetki", e.message)
        }
        val j: String? = if (sonuc.hasResolution()) {
            if (!sor) throw ApiHata("yetki", "izin_gerekli")
            val p = sonuc.pendingIntent ?: throw ApiHata("yetki", "izin_gerekli")
            val r = pencere?.invoke(p) ?: throw ApiHata("yetki", "iptal")
            r.accessToken
        } else sonuc.accessToken
        if (j.isNullOrBlank()) throw ApiHata("yetki", "iptal")
        jetonlar[hesap] = j to System.currentTimeMillis()
        val a = Hesaplar.aktif()
        if ((a == null || a.platform == "yt") && hesap == eposta()) Ayar.googleBagli = true
        j
    }

    /** Gmail seçtirir (iptal edilirse hata) */
    suspend fun gmailSec(): String = hesapSecici?.invoke()?.takeIf { it.isNotBlank() } ?: throw ApiHata("yetki", "iptal")
}
