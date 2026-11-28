package com.benim.kanalkocu.veri

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/**
 * Uygulama ayarları ve kayıtlar (telefonda kalır). Eski web sürümüyle aynı dosya ("kanal"):
 * anahtar, kanal, rakipler, anlik, uyari değerleri güncellemeden sonra korunur.
 */
object Ayar {
    private lateinit var sp: SharedPreferences

    /** Her değişiklikte artar; ekranlar bunu okuyarak yeniden çizilir. */
    var surum by mutableIntStateOf(0)
        private set

    fun baslat(c: Context) {
        sp = c.getSharedPreferences("kanal", Context.MODE_PRIVATE)
        hesapId = sp.getString("aktifHesap", "") ?: ""
    }

    /** Tüm hesaplar için ortak olan anahtarlar; geri kalanlar etkin hesaba özeldir. */
    private val GENEL = setOf("anahtar", "aiAnahtar", "aiModel", "aiModeller", "aiResimModel", "tema", "tanitimGoruldu", "uyari",
        "hesaplar", "aktifHesap", "kota", "kurulumAcildi", "aiEkler", "ttIstemci", "ttGizli", "ttDurum", "dil", "kilavuzGoruldu")

    /** Etkin hesabın kimliği. "ilk" ya da boşsa eski (öneksiz) anahtarlar kullanılır. */
    var hesapId: String = ""
        private set

    private fun ad(k: String) = if (k in GENEL || hesapId.isBlank() || hesapId == "ilk") k else "h:$hesapId:$k"

    fun s(k: String, d: String = ""): String = sp.getString(ad(k), d) ?: d
    fun koy(k: String, v: String?) {
        val e = sp.edit(); e?.putString(ad(k), v ?: ""); e?.apply(); surum++
    }

    /** Belirli bir hesabın kaydını okur (etkin hesap değiştirmeden) */
    fun hesaptan(id: String, k: String, d: String = ""): String = sp.getString(if (id.isBlank() || id == "ilk") k else "h:$id:$k", d) ?: d

    fun hesapSec(id: String) { hesapId = id; val e = sp.edit(); e?.putString("aktifHesap", id); e?.apply(); surum++ }

    /** Bir hesabın tüm özel kayıtlarını siler */
    fun hesapSil(id: String) {
        if (id.isBlank() || id == "ilk") return
        val e = sp.edit() ?: return
        sp.all.keys.filter { it.startsWith("h:$id:") }.forEach { e.remove(it) }; e.apply(); surum++
    }

    fun b(k: String, d: Boolean = false) = s(k, if (d) "1" else "0") == "1"
    fun bKoy(k: String, v: Boolean) = koy(k, if (v) "1" else "0")

    fun dizi(k: String): JSONArray = try { JSONArray(s(k, "[]").ifBlank { "[]" }) } catch (e: Exception) { JSONArray() }
    fun diziKoy(k: String, v: JSONArray) = koy(k, v.toString())
    fun nesne(k: String): JSONObject? = try { s(k).takeIf { it.isNotBlank() }?.let { JSONObject(it) } } catch (e: Exception) { null }
    fun nesneKoy(k: String, v: JSONObject?) = koy(k, v?.toString() ?: "")

    var anahtar: String get() = s("anahtar").trim(); set(v) = koy("anahtar", v.trim())
    var aiAnahtar: String get() = s("aiAnahtar").trim(); set(v) = koy("aiAnahtar", v.trim())
    var aiModel: String get() = s("aiModel", "gemini-2.5-flash"); set(v) = koy("aiModel", v)
    var kanal: String get() = s("kanal"); set(v) = koy("kanal", v)
    var kanalAd: String get() = s("kanalAd"); set(v) = koy("kanalAd", v)
    var nis: String get() = s("nis"); set(v) = koy("nis", v)
    var icerikDili: String get() = s("icerikDili", "en"); set(v) = koy("icerikDili", v)
    var bolge: String get() = s("bolge", "US"); set(v) = koy("bolge", v)
    var bolgeler: List<String>
        get() = s("bolgeler", "US,GB,DE").split(",").filter { it.isNotBlank() }
        set(v) = koy("bolgeler", v.joinToString(","))
    var tema: String get() = s("tema", "koyu"); set(v) = koy("tema", v)
    var googleBagli: Boolean get() = b("googleBagli"); set(v) = bKoy("googleBagli", v)
    var tanitimGoruldu: Boolean get() = b("tanitimGoruldu"); set(v) = bKoy("tanitimGoruldu", v)
    var uyari: Boolean get() = s("uyari", "1") != "0"; set(v) = koy("uyari", if (v) "1" else "0")
    var hedefAbone: Int get() = s("hedefAbone", "1000").toIntOrNull() ?: 1000; set(v) = koy("hedefAbone", v.toString())
    var saatKaynak: String get() = s("saatKaynak", "hedef"); set(v) = koy("saatKaynak", v)

    /** Veri çekmeye hazır mı: Google bağlı ya da API anahtarı var */
    fun hazir() = googleBagli || anahtar.isNotBlank() || Yetki.varMi()

    fun nisMetni() = nis.ifBlank { kanalAd }

    /* --- Rakipler --- */
    data class Rakip(val id: String, val ad: String, val y: String, val resim: String)

    var rakipler: List<Rakip>
        get() = dizi("rakipler").let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }.map { Rakip(it.optString("id"), it.optString("ad"), it.optString("y"), it.optString("resim")) } }
        set(v) = diziKoy("rakipler", JSONArray(v.map { JSONObject().put("id", it.id).put("ad", it.ad).put("y", it.y).put("resim", it.resim) }))

    /* --- Liste yardımcıları --- */
    fun metinListesi(k: String): List<String> = dizi(k).let { a -> (0 until a.length()).map { a.optString(it) } }
    fun metinListesiKoy(k: String, v: List<String>) = diziKoy(k, JSONArray(v))
    fun nesneListesi(k: String): List<JSONObject> = dizi(k).let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) } }
    fun nesneListesiKoy(k: String, v: List<JSONObject>) = diziKoy(k, JSONArray(v))

    /* --- Fikir defteri --- */
    fun fikirEkle(baslik: String, not: String): Boolean {
        val l = nesneListesi("fikirler").toMutableList()
        if (l.any { it.optString("b") == baslik }) return false
        l.add(0, JSONObject().put("b", baslik).put("n", not).put("z", System.currentTimeMillis()).put("d", "yeni"))
        nesneListesiKoy("fikirler", l.take(300)); return true
    }
}
