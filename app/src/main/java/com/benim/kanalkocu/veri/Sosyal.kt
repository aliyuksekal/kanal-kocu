package com.benim.kanalkocu.veri

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/* ---------- Instagram / TikTok ortak modelleri ---------- */
data class Profil(
    val ad: String, val kullanici: String, val resim: String, val takipci: Long, val takip: Long,
    val begeni: Long, val gonderi: Long, val bio: String = ""
)

data class Icerik(
    val id: String, val baslik: String, val resim: String, val link: String, val zaman: Long,
    val izl: Long, val beg: Long, val yor: Long, val pay: Long, val kayit: Long, val sure: Int, val tur: String
) {
    var kat: Double = 1.0
    val saat: Double get() = maxOf(1.0, (System.currentTimeMillis() - zaman) / 3_600_000.0)
    val etkilesim: Double get() = if (izl > 0) (beg + yor + pay + kayit).toDouble() / izl else 0.0
}

/** Her içeriği hesabın medyan izlenmesine göre işaretler (eski içerikler esas alınır) */
fun List<Icerik>.katla(): List<Icerik> {
    val eski = filter { it.saat > 48 }.map { it.izl.toDouble() }.ifEmpty { map { it.izl.toDouble() } }.sorted()
    val med = if (eski.isEmpty()) 0.0 else eski[eski.size / 2]
    forEach { it.kat = if (med > 0) it.izl / med else 1.0 }
    return this
}

private fun isoOku(s: String?): Long {
    if (s.isNullOrBlank()) return System.currentTimeMillis()
    for (f in listOf("yyyy-MM-dd'T'HH:mm:ssZ", "yyyy-MM-dd'T'HH:mm:ss'Z'")) {
        try { return SimpleDateFormat(f, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s)!!.time } catch (_: Exception) {}
    }
    return System.currentTimeMillis()
}

/* ---------- Instagram (Instagram girişli API: Profesyonel hesap + erişim jetonu) ---------- */
object Instagram {
    private const val T = "https://graph.instagram.com/"

    private fun hata(d: Int, m: String): ApiHata {
        val e = try { JSONObject(m).optJSONObject("error") } catch (_: Exception) { null } ?: return ApiHata(if (d == 0) "ag" else "igHata", m.take(200), d)
        return ApiHata(if (e.optInt("code") == 190 || e.optString("type") == "OAuthException" && d == 401) "igJeton" else "igHata", e.optString("message"), d)
    }

    private suspend fun al(yol: String, p: Map<String, Any?>, jeton: String, ttl: Int = 30): JSONObject {
        if (jeton.isBlank()) throw ApiHata("igBagliDegil")
        val ok = "ig:" + jeton.takeLast(12) + ":" + yol + "?" + Ag.sorgu(p)
        if (ttl > 0) Onbellek.al(ok, ttl)?.let { return JSONObject(it) }
        val r = Ag.istek("GET", T + yol + "?" + Ag.sorgu(p + ("access_token" to jeton)))
        if (r.durum != 200) throw hata(r.durum, r.metin)
        if (ttl > 0) Onbellek.koy(ok, r.metin)
        return JSONObject(r.metin)
    }

    fun bagli() = Ayar.s("igJeton").isNotBlank()
    fun bagliHesap(id: String) = Ayar.hesaptan(id, "igJeton").isNotBlank()

    /** 60 günlük jetonu haftada bir yeniler */
    private suspend fun jeton(): String {
        val j = Ayar.s("igJeton")
        val z = Ayar.s("igJetonZaman").toLongOrNull() ?: 0
        if (j.isNotBlank() && System.currentTimeMillis() - z > 7 * 86_400_000L) {
            try {
                val r = Ag.istek("GET", T + "refresh_access_token?grant_type=ig_refresh_token&access_token=" + Ag.k(j))
                if (r.durum == 200) JSONObject(r.metin).optString("access_token").takeIf { it.isNotBlank() }?.let {
                    Ayar.koy("igJeton", it); Ayar.koy("igJetonZaman", System.currentTimeMillis().toString()); return it
                }
            } catch (_: Exception) {}
        }
        return j
    }

    suspend fun profil(j: String? = null): Profil {
        val o = al("me", mapOf("fields" to "user_id,username,name,profile_picture_url,followers_count,follows_count,media_count,biography"), j ?: jeton(), if (j == null) 30 else 0)
        return Profil(o.optString("name"), o.optString("username"), o.optString("profile_picture_url"), o.optLong("followers_count"),
            o.optLong("follows_count"), 0, o.optLong("media_count"), o.optString("biography"))
    }

    suspend fun icerikler(adet: Int = 24): List<Icerik> = coroutineScope {
        val j = jeton()
        val o = al("me/media", mapOf("fields" to "id,caption,media_type,media_product_type,media_url,thumbnail_url,permalink,timestamp,like_count,comments_count", "limit" to adet), j)
        val l = o.optJSONArray("data").nesneler()
        l.map { m ->
            async {
                val ins = try {
                    al(m.optString("id") + "/insights", mapOf("metric" to "views,reach,saved,shares"), j, 60).optJSONArray("data").nesneler()
                        .associate { it.optString("name") to (it.optJSONArray("values").nesneler().firstOrNull()?.optLong("value") ?: it.optJSONObject("total_value")?.optLong("value") ?: 0L) }
                } catch (_: Exception) {
                    try {
                        al(m.optString("id") + "/insights", mapOf("metric" to "reach,saved"), j, 60).optJSONArray("data").nesneler()
                            .associate { it.optString("name") to (it.optJSONArray("values").nesneler().firstOrNull()?.optLong("value") ?: 0L) }
                    } catch (_: Exception) { emptyMap() }
                }
                val video = m.optString("media_type") == "VIDEO"
                Icerik(m.optString("id"), m.optString("caption").lineSequence().firstOrNull()?.take(120) ?: "",
                    if (video) m.optString("thumbnail_url") else m.optString("media_url"), m.optString("permalink"), isoOku(m.optString("timestamp")),
                    ins["views"] ?: ins["reach"] ?: 0, m.optLong("like_count"), m.optLong("comments_count"), ins["shares"] ?: 0, ins["saved"] ?: 0, 0,
                    if (m.optString("media_product_type") == "REELS") "reels" else m.optString("media_type").lowercase())
            }
        }.map { it.await() }.katla()
    }
}

/* ---------- TikTok (Login Kit + Display API) ---------- */
object TikTok {
    /** Uygulamanın web sayfası: TikTok girişten sonra buraya, sayfa da uygulamaya yönlendirir */
    const val YONLENDIR = "https://aliyuksekal.github.io/kanal-kocu/tiktok.html"
    private const val T = "https://open.tiktokapis.com/v2/"
    const val KAPSAM = "user.info.basic,user.info.profile,user.info.stats,video.list"

    data class Jeton(val jeton: String, val yenile: String, val bitis: Long, val openId: String)

    var istemci: String get() = Ayar.s("ttIstemci"); set(v) = Ayar.koy("ttIstemci", v.trim())
    var gizli: String get() = Ayar.s("ttGizli"); set(v) = Ayar.koy("ttGizli", v.trim())

    fun girisAdresi(durum: String) = "https://www.tiktok.com/v2/auth/authorize/?" + Ag.sorgu(mapOf(
        "client_key" to istemci, "scope" to KAPSAM, "response_type" to "code", "redirect_uri" to YONLENDIR, "state" to durum))

    private fun hata(d: Int, m: String): ApiHata {
        val o = try { JSONObject(m) } catch (_: Exception) { null } ?: return ApiHata(if (d == 0) "ag" else "ttHata", m.take(200), d)
        val e = o.optJSONObject("error")
        val kod = e?.optString("code") ?: o.optString("error")
        val msj = e?.optString("message")?.ifBlank { null } ?: o.optString("error_description").ifBlank { kod }
        return ApiHata(if (kod.contains("token", true) || d == 401) "ttJeton" else "ttHata", msj, d)
    }

    private suspend fun jetonIstegi(govde: Map<String, Any?>): Jeton {
        val r = Ag.istek("POST", T + "oauth/token/", mapOf("Content-Type" to "application/x-www-form-urlencoded", "Cache-Control" to "no-cache"), Ag.sorgu(govde))
        val o = try { JSONObject(r.metin) } catch (_: Exception) { throw hata(r.durum, r.metin) }
        if (r.durum != 200 || o.optString("access_token").isBlank()) throw hata(r.durum, r.metin)
        return Jeton(o.optString("access_token"), o.optString("refresh_token"), System.currentTimeMillis() + o.optLong("expires_in", 86400) * 1000, o.optString("open_id"))
    }

    suspend fun kodDegistir(kod: String): Jeton {
        if (istemci.isBlank() || gizli.isBlank()) throw ApiHata("ttAnahtarYok")
        return jetonIstegi(mapOf("client_key" to istemci, "client_secret" to gizli, "code" to kod, "grant_type" to "authorization_code", "redirect_uri" to YONLENDIR))
    }

    fun jetonKaydet(t: Jeton) {
        Ayar.koy("ttJeton", t.jeton); Ayar.koy("ttYenile", t.yenile); Ayar.koy("ttBitis", t.bitis.toString())
    }

    fun bagli() = Ayar.s("ttJeton").isNotBlank()

    private suspend fun jeton(): String {
        val j = Ayar.s("ttJeton"); if (j.isBlank()) throw ApiHata("ttBagliDegil")
        if ((Ayar.s("ttBitis").toLongOrNull() ?: 0) - 120_000 > System.currentTimeMillis()) return j
        val y = Ayar.s("ttYenile"); if (y.isBlank() || istemci.isBlank() || gizli.isBlank()) return j
        val t = jetonIstegi(mapOf("client_key" to istemci, "client_secret" to gizli, "grant_type" to "refresh_token", "refresh_token" to y))
        jetonKaydet(t); return t.jeton
    }

    suspend fun profil(j: String? = null): Profil {
        val jt = j ?: jeton()
        val ok = "tt:p:" + jt.takeLast(12)
        val metin = (if (j == null) Onbellek.al(ok, 30) else null) ?: run {
            val r = Ag.istek("GET", T + "user/info/?fields=open_id,avatar_url,display_name,username,bio_description,follower_count,following_count,likes_count,video_count",
                mapOf("Authorization" to "Bearer $jt"))
            if (r.durum != 200) throw hata(r.durum, r.metin)
            Onbellek.koy(ok, r.metin); r.metin
        }
        val u = JSONObject(metin).optJSONObject("data")?.optJSONObject("user") ?: JSONObject()
        return Profil(u.optString("display_name"), u.optString("username"), u.optString("avatar_url"), u.optLong("follower_count"),
            u.optLong("following_count"), u.optLong("likes_count"), u.optLong("video_count"), u.optString("bio_description"))
    }

    suspend fun icerikler(adet: Int = 20): List<Icerik> {
        val jt = jeton()
        val ok = "tt:v:" + jt.takeLast(12)
        val metin = Onbellek.al(ok, 30) ?: run {
            val r = Ag.istek("POST", T + "video/list/?fields=id,title,video_description,create_time,cover_image_url,share_url,duration,view_count,like_count,comment_count,share_count",
                mapOf("Authorization" to "Bearer $jt", "Content-Type" to "application/json"), JSONObject().put("max_count", minOf(20, adet)).toString())
            if (r.durum != 200) throw hata(r.durum, r.metin)
            Onbellek.koy(ok, r.metin); r.metin
        }
        return JSONObject(metin).optJSONObject("data")?.optJSONArray("videos").nesneler().map { v ->
            Icerik(v.optString("id"), v.optString("title").ifBlank { v.optString("video_description") }.lineSequence().firstOrNull()?.take(120) ?: "",
                v.optString("cover_image_url"), v.optString("share_url"), v.optLong("create_time") * 1000, v.optLong("view_count"), v.optLong("like_count"),
                v.optLong("comment_count"), v.optLong("share_count"), 0, v.optInt("duration"), "video")
        }.katla()
    }
}

/** Etkin Instagram/TikTok hesabının verisi */
object Sosyal {
    suspend fun profil(): Profil = if (Hesaplar.platform == Hesaplar.IG) Instagram.profil() else TikTok.profil()
    suspend fun icerikler(): List<Icerik> = if (Hesaplar.platform == Hesaplar.IG) Instagram.icerikler() else TikTok.icerikler()
    fun bagli(): Boolean = if (Hesaplar.platform == Hesaplar.IG) Instagram.bagli() else TikTok.bagli()
}
