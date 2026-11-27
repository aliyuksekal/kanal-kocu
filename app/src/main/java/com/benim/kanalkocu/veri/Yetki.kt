package com.benim.kanalkocu.veri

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

/** Google hesabı izni (YouTube okuma, Analytics, video bilgisi yazma). */
object Yetki {
    val KAPSAM = listOf(
        Scope("https://www.googleapis.com/auth/youtube.readonly"),
        Scope("https://www.googleapis.com/auth/yt-analytics.readonly"),
        Scope("https://www.googleapis.com/auth/youtube.force-ssl")
    )
    private var jeton: String? = null
    private var zaman = 0L
    private val kilit = Mutex()

    /** Ekran açıkken izin penceresini gösteren işlev (AnaEkran kurar). */
    var pencere: (suspend (PendingIntent) -> AuthorizationResult?)? = null

    fun unut() { jeton = null; zaman = 0 }

    /** Erişim jetonu. sor=true ise gerekirse izin penceresi açılır. */
    suspend fun al(c: Context, sor: Boolean = false): String = kilit.withLock {
        jeton?.let { if (System.currentTimeMillis() - zaman < 45 * 60_000) return it }
        val istek = AuthorizationRequest.builder().setRequestedScopes(KAPSAM).build()
        val sonuc = try {
            Identity.getAuthorizationClient(c).authorize(istek).await()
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
        jeton = j; zaman = System.currentTimeMillis()
        Ayar.googleBagli = true
        j
    }
}
