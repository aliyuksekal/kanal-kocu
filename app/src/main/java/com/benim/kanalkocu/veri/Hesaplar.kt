package com.benim.kanalkocu.veri

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Kayıtlı hesaplar (YouTube, Instagram, TikTok). Bilgiler yalnızca telefonda tutulur.
 * "grup": aynı kişiye / markaya ait hesaplar (YouTube'da Gmail adresi; Instagram/TikTok eklenirken seçilir).
 */
data class Hesap(
    val id: String, val platform: String, val ad: String, val kullanici: String = "", val resim: String = "",
    val eposta: String = "", val grup: String = "", val kanalId: String = ""
) {
    fun json(): JSONObject = JSONObject().put("id", id).put("p", platform).put("ad", ad).put("k", kullanici).put("r", resim)
        .put("e", eposta).put("g", grup).put("c", kanalId)

    /** Gruplamada kullanılan ad */
    val grupAdi: String get() = grup.ifBlank { eposta }.ifBlank { ad }

    companion object {
        fun oku(o: JSONObject) = Hesap(o.optString("id"), o.optString("p", "yt"), o.optString("ad"), o.optString("k"), o.optString("r"),
            o.optString("e"), o.optString("g"), o.optString("c"))
    }
}

object Hesaplar {
    const val YT = "yt"; const val IG = "ig"; const val TT = "tt"

    fun liste(): List<Hesap> { Ayar.surum; return Ayar.nesneListesi("hesaplar").map { Hesap.oku(it) }.filter { it.id.isNotBlank() } }
    private fun kaydet(l: List<Hesap>) = Ayar.nesneListesiKoy("hesaplar", l.map { it.json() })

    fun aktif(): Hesap? { val l = liste(); return l.firstOrNull { it.id == Ayar.hesapId } ?: l.firstOrNull() }

    /** Etkin platform: yt, ig ya da tt */
    val platform: String get() = aktif()?.platform ?: YT

    fun yeniId() = "h" + System.currentTimeMillis().toString(36)

    fun gec(id: String) { if (id != Ayar.hesapId) Ayar.hesapSec(id) }

    /** Ekler ya da aynı kimlikli hesabı günceller */
    fun koy(h: Hesap) {
        val l = liste().toMutableList()
        val i = l.indexOfFirst { it.id == h.id }
        if (i >= 0) l[i] = h else l.add(h)
        kaydet(l)
    }

    fun sil(id: String) {
        kaydet(liste().filter { it.id != id })
        Ayar.hesapSil(id)
        if (Ayar.hesapId == id) Ayar.hesapSec(liste().firstOrNull()?.id ?: "")
    }

    /** Eski sürümden gelen tek kanalı "ilk" hesap yapar; hesap yokken bağlantı kurulduysa da öyle */
    fun esitle() {
        if (liste().isNotEmpty()) { if (Ayar.hesapId.isBlank()) Ayar.hesapSec(liste().first().id); return }
        if (Ayar.hesapId.isNotBlank() && Ayar.hesapId != "ilk") return
        if (Ayar.kanal.isBlank() && !Ayar.googleBagli) return
        kaydet(listOf(Hesap("ilk", YT, Ayar.kanalAd.ifBlank { "YouTube" }, kanalId = Ayar.kanal)))
        Ayar.hesapSec("ilk")
    }

    /** Etkin YouTube hesabının adını/resmini kanaldan günceller */
    fun kanaldanGuncelle(k: Kanal) {
        val a = aktif() ?: return
        if (a.platform != YT) return
        if (a.ad != k.ad || a.resim != k.resim || a.kanalId != k.id || a.kullanici != k.ozelAd) koy(a.copy(ad = k.ad, resim = k.resim, kanalId = k.id, kullanici = k.ozelAd))
    }

    fun profildenGuncelle(p: Profil) {
        val a = aktif() ?: return
        if (a.platform == YT) return
        if (a.ad != p.ad || a.resim != p.resim || a.kullanici != p.kullanici) koy(a.copy(ad = p.ad.ifBlank { a.ad }, resim = p.resim, kullanici = p.kullanici.ifBlank { a.kullanici }))
    }

    /** Etkin hesapla aynı gruptakiler (etkin dahil) ve diğerleri */
    fun gruplar(): Pair<List<Hesap>, List<Hesap>> {
        val l = liste(); val a = aktif() ?: return emptyList<Hesap>() to l
        val ayni = l.filter { it.grupAdi.equals(a.grupAdi, true) }
        return ayni to l.filter { it !in ayni }
    }

    fun grupAdlari(): List<String> = liste().map { it.grupAdi }.filter { it.isNotBlank() }.distinct()

    /**
     * Yeni bir Google hesabı (YouTube kanalı) ekler: Gmail seçtirir, izin alır, kanalı bulur.
     * Kanal zaten kayıtlıysa o hesaba geçer.
     */
    suspend fun googleEkle(c: Context, secilen: String? = null): Hesap {
        val e = secilen ?: Yetki.gmailSec()
        Yetki.al(c, true, e)
        val j = com.benim.kanalkocu.veri.YT.al("channels", mapOf("part" to com.benim.kanalkocu.veri.YT.PARCA_KANAL, "mine" to "true"), 0, true, e)
        val k = j.optJSONArray("items").nesneler().firstOrNull()?.let { kanalDuzle(it) }
        val l = liste()
        val var_ = l.firstOrNull { it.platform == YT && ((k != null && it.kanalId == k.id) || (k == null && it.eposta == e)) }
        val h = var_?.copy(eposta = e, grup = var_.grup.ifBlank { e })
            ?: Hesap(if (l.isEmpty() && Ayar.hesapId.isBlank()) "ilk" else yeniId(), YT, k?.ad ?: e.substringBefore("@"), k?.ozelAd ?: "", k?.resim ?: "", e, e, k?.id ?: "")
        koy(h); gec(h.id)
        Ayar.googleBagli = true
        if (k != null) { Ayar.kanal = k.id; Ayar.kanalAd = k.ad }
        return h
    }

    /** Etkin YouTube hesabını bir Gmail adresine bağlar (Ayarlar → Google bağla) */
    suspend fun googleBagla(c: Context) {
        esitle()
        val e = Yetki.gmailSec()
        Yetki.al(c, true, e)
        val a = aktif()
        if (a == null || a.platform != YT) { googleEkle(c, e); return }
        koy(a.copy(eposta = e, grup = a.grup.ifBlank { e }))
        Ayar.googleBagli = true
    }

    /** Herkese açık bir YouTube kanalını (bağlantı / @ad) Google izni olmadan ekler */
    suspend fun kanalEkle(girdi: String, grup: String): Hesap {
        val k = com.benim.kanalkocu.veri.YT.kanalBul(girdi)
        liste().firstOrNull { it.platform == YT && it.kanalId == k.id }?.let { gec(it.id); return it }
        val h = Hesap(yeniId(), YT, k.ad, k.ozelAd, k.resim, "", grup, k.id)
        koy(h); gec(h.id); Ayar.kanal = k.id; Ayar.kanalAd = k.ad
        return h
    }

    /** Instagram hesabını erişim jetonuyla ekler */
    suspend fun instagramEkle(jeton: String, grup: String): Hesap {
        val p = Instagram.profil(jeton.trim())
        val var_ = liste().firstOrNull { it.platform == IG && it.kullanici.equals(p.kullanici, true) }
        val h = (var_ ?: Hesap(yeniId(), IG, p.ad.ifBlank { p.kullanici }, p.kullanici, p.resim, "", grup)).copy(resim = p.resim)
        koy(h); gec(h.id)
        Ayar.koy("igJeton", jeton.trim()); Ayar.koy("igJetonZaman", System.currentTimeMillis().toString())
        return h
    }

    /** TikTok girişinden dönen kodla hesabı ekler */
    suspend fun tiktokEkle(kod: String, grup: String): Hesap {
        val t = TikTok.kodDegistir(kod)
        val p = TikTok.profil(t.jeton)
        val var_ = liste().firstOrNull { it.platform == TT && it.kanalId == t.openId }
        val h = (var_ ?: Hesap(yeniId(), TT, p.ad, p.kullanici, p.resim, "", grup, t.openId)).copy(resim = p.resim)
        koy(h); gec(h.id)
        TikTok.jetonKaydet(t)
        return h
    }

    /** Bağlantısız (yalnızca yapay zekâ araçları için) Instagram / TikTok hesabı */
    fun elleEkle(platform: String, kullanici: String, grup: String): Hesap {
        val ad = kullanici.trim().removePrefix("@")
        val h = Hesap(yeniId(), platform, ad, ad, "", "", grup)
        koy(h); gec(h.id); return h
    }

    fun ytHesaplari() = liste().filter { it.platform == YT }
    fun jsonDizi(l: List<Hesap>) = JSONArray(l.map { it.json() })
}
