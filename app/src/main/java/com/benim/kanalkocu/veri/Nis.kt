package com.benim.kanalkocu.veri

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/* ---------- Niş Bulucu: yükselen kanallar ve patlayan videolar ---------- */

data class NisKanal(
    val id: String, val ad: String, val resim: String, val ulke: String, val acilis: String,
    val abone: Long, val izl: Long, val video: Long, val konu: String, val kat: String, val shortsOran: Double,
    val gunlukAbone: Double, val gunlukIzl: Double, val puan: Int, val gecmis: List<Long>
) {
    val yasGun: Int get() = Nis.gunFarki(acilis)
    val ortIzl: Long get() = izl / max(1, video)
    val izlAbone: Double get() = if (abone > 0) ortIzl.toDouble() / abone else 0.0
    val shorts: Boolean get() = shortsOran >= 0.6
}

data class NisVideo(
    val id: String, val baslik: String, val kanalId: String, val kanalAd: String, val yayin: String,
    val izl: Long, val sure: Int, val kat: String, val konu: String, val abone: Long, val oran: Double
) {
    val kisa: Boolean get() = sure in 1..180
    val resim: String get() = "https://i.ytimg.com/vi/$id/mqdefault.jpg"
}

/** Gece tarayıcısının ölçtüğü bir niş (arama kelimesi) */
data class NisOlcum(
    val kelime: String, val konu: String, val puan: Int, val onceki: Int?, val kesif: Boolean, val olcum: String, val ilk: String,
    val toplamIzl: Long, val gencPay: Double, val gencKanal: Int, val medyanAbone: Long, val patlayan: Int, val shortsOran: Double,
    val kat: String, val kanallar: List<String>, val videolar: List<String>
) {
    /** 0 kolay, 1 orta, 2 zor */
    val karar: Int get() = if (gencPay >= 0.35) 0 else if (gencPay >= 0.15) 1 else 2
    val trend: Int get() = onceki?.let { puan - it } ?: 0
    val yeni: Boolean get() = kesif && Nis.gunFarki(ilk) <= 4
    val ad: String get() = kelime.split(" ").joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
}

data class NisVeri(val guncel: Long, val konular: List<String>, val kanallar: List<NisKanal>, val videolar: List<NisVideo>,
                   val nisler: List<NisOlcum> = emptyList(), val kesifSirada: Int = 0, val yerel: Boolean = false) {
    val kanalHarita: Map<String, NisKanal> by lazy { kanallar.associateBy { it.id } }
    val videoHarita: Map<String, NisVideo> by lazy { videolar.associateBy { it.id } }
}

/** Canlı arama sonucu. karar: 0 = yeni kanallar kazanıyor, 1 = karışık, 2 = büyük kanallar hâkim */
data class CanliSonuc(val kanallar: List<NisKanal>, val videolar: List<NisVideo>, val karar: Int, val gencPay: Double, val medyanAbone: Long)

object Nis {
    /** Gece tarayıcısının (GitHub Actions) yazdığı herkese açık dosya */
    const val ADRES = "https://raw.githubusercontent.com/aliyuksekal/kanal-kocu/nis/nis.json"

    private fun gunBicim() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }

    fun gunFarki(gun: String): Int = try {
        max(1, ((System.currentTimeMillis() - gunBicim().parse(gun)!!.time) / 86_400_000L).toInt())
    } catch (_: Exception) { 3650 }

    /** Tarayıcıdaki formülün aynısı (0-100) */
    fun puanla(abone: Long, izl: Long, video: Long, yasGun: Int, gunlukIzl: Double): Int {
        val ort = izl.toDouble() / max(1, video)
        val oran = ort / max(100, abone)
        val p = 32 * min(1.0, log10(1 + oran * 4) / log10(9.0)) +
            24 * (1 - min(yasGun, 730) / 730.0) +
            28 * min(1.0, log10(1 + gunlukIzl) / 5.5) +
            16 * min(1.0, 40.0 / max(40L, video))
        return p.coerceIn(0.0, 100.0).roundToInt()
    }

    /* ---------- Veritabanı ---------- */
    /** GitHub'daki paylaşılan veritabanı (gece tarayıcısı). Yoksa null. */
    suspend fun uzak(ttlDk: Int = 180): NisVeri? {
        val ok = "nis:db"
        val metin = Onbellek.al(ok, ttlDk) ?: run {
            val r = Ag.istek("GET", ADRES, zamanAsimi = 60_000)
            if (r.durum == 404) return null
            if (r.durum != 200) throw ApiHata(if (r.durum == 0) "ag" else "genel", "HTTP ${r.durum}", r.durum)
            Onbellek.koy(ok, r.metin); r.metin
        }
        return coz(JSONObject(metin))
    }

    /** Bu telefonda yapılan taramanın sonucu. Yoksa null. */
    fun yerel(): NisVeri? = try { NisTarayici.oku(YT.bag)?.let { coz(JSONObject(it)).copy(yerel = true) } } catch (_: Exception) { null }

    /** Paylaşılan ve yerel veritabanından hangisi daha yeniyse o */
    suspend fun veritabani(ttlDk: Int = 180): NisVeri? {
        val y = withContext(Dispatchers.IO) { yerel() }
        val u = try { uzak(ttlDk) } catch (e: Exception) { if (y == null) throw e else null }
        return listOfNotNull(u, y).maxByOrNull { it.guncel }
    }

    private fun coz(j: JSONObject): NisVeri {
        val kanallar = j.optJSONArray("kanallar").nesneler().map { k ->
            val g = k.optJSONArray("g")
            val gecmis = if (g == null) emptyList() else (0 until g.length()).mapNotNull { g.optJSONArray(it)?.optLong(1) }
            NisKanal(
                k.optString("id"), k.optString("ad"), k.optString("r"), k.optString("u"), k.optString("ac"),
                k.optLong("a"), k.optLong("i"), k.optLong("v"), k.optString("t"), k.optString("c"), k.optDouble("sk", 0.0),
                k.optDouble("ga", 0.0), k.optDouble("gi", 0.0), k.optInt("p"), gecmis
            )
        }
        val videolar = j.optJSONArray("videolar").nesneler().map { v ->
            NisVideo(v.optString("id"), v.optString("b"), v.optString("k"), v.optString("ka"), v.optString("y"),
                v.optLong("i"), v.optInt("s"), v.optString("c"), v.optString("t"), v.optLong("a"), v.optDouble("x", 0.0))
        }
        val nisler = j.optJSONArray("nisler").nesneler().map { n ->
            NisOlcum(n.optString("k"), n.optString("t"), n.optInt("p"), if (n.has("op")) n.optInt("op") else null, n.optInt("y") == 1,
                n.optString("olc"), n.optString("ilk"), n.optLong("ti"), n.optDouble("gp", 0.0), n.optInt("yk"), n.optLong("ma"), n.optInt("px"),
                n.optDouble("sk", 0.0), n.optString("c"), n.optJSONArray("kn").metinler(), n.optJSONArray("vd").metinler())
        }.filter { it.kelime.isNotBlank() }
        val kesif = (j.opt("kesif") as? org.json.JSONArray)?.length() ?: j.optInt("kesif")
        return NisVeri(tarihOku(j.optString("guncel")), j.optJSONArray("konular").metinler(), kanallar, videolar, nisler, kesif)
    }

    /* ---------- Canlı arama (kullanıcının kendi API anahtarıyla, ~102 birim) ---------- */
    suspend fun canliAra(q: String): CanliSonuc {
        val son = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(System.currentTimeMillis() - 30 * 86_400_000L)
        val a = YT.ara(q.trim(), bolge = Ayar.bolge, siralama = "viewCount", adet = 50, sonra = son, dil = Ayar.icerikDili)
        if (a.videolar.isEmpty()) return CanliSonuc(emptyList(), emptyList(), 1, 0.0, 0)
        val kn = YT.kanallar(a.videolar.map { it.kanalId }, 720).associateBy { it.id }
        val grup = a.videolar.groupBy { it.kanalId }
        val kanallar = kn.values.map { k ->
            val vs = grup[k.id].orEmpty()
            val yas = gunFarki(k.acilis)
            val kats = vs.map { it.kategori }.filter { it.isNotBlank() }
            NisKanal(k.id, k.ad, k.resim, k.ulke, k.acilis, k.abone, k.izl, k.video, q.trim(),
                kats.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: "",
                if (vs.isEmpty()) 0.0 else vs.count { it.kisa }.toDouble() / vs.size,
                k.abone.toDouble() / yas, k.izl.toDouble() / yas, puanla(k.abone, k.izl, k.video, yas, k.izl.toDouble() / yas), emptyList())
        }.sortedByDescending { it.puan }
        val videolar = a.videolar.mapNotNull { v ->
            val k = kn[v.kanalId] ?: return@mapNotNull null
            if (k.aboneGizli || k.abone <= 0) return@mapNotNull null
            NisVideo(v.id, v.baslik, v.kanalId, v.kanalAd, gunBicim().format(v.yayin), v.izl, v.sure, v.kategori, q.trim(), k.abone,
                v.izl.toDouble() / max(200, k.abone))
        }.filter { it.oran >= 1.5 }.sortedByDescending { it.oran }
        val toplam = a.videolar.sumOf { it.izl }.toDouble()
        val genc = a.videolar.filter { (kn[it.kanalId]?.let { k -> gunFarki(k.acilis) } ?: 9999) <= 365 }.sumOf { it.izl }.toDouble()
        val pay = if (toplam > 0) genc / toplam else 0.0
        val med = Puan.medyan(kn.values.filter { !it.aboneGizli }.map { it.abone.toDouble() }).toLong()
        val karar = if (pay >= 0.35) 0 else if (pay >= 0.15) 1 else 2
        return CanliSonuc(kanallar, videolar, karar, pay, med)
    }

    /* ---------- Kazanç tahmini (çok kaba; ABD ağırlıklı izleyici varsayımı) ---------- */
    private val RPM = mapOf(
        "28" to (5.0 to 15.0), "27" to (4.0 to 12.0), "26" to (3.0 to 10.0), "2" to (4.0 to 12.0), "25" to (2.0 to 6.0),
        "22" to (2.0 to 6.0), "19" to (2.0 to 7.0), "24" to (1.5 to 5.0), "17" to (1.5 to 5.0), "15" to (1.5 to 5.0),
        "1" to (1.5 to 5.0), "29" to (1.5 to 5.0), "23" to (1.0 to 4.0), "20" to (1.0 to 4.0), "10" to (0.5 to 2.0)
    )

    /** 1000 izlenme başına dolar (alt, üst) */
    fun rpm(kat: String, shortsOran: Double): Pair<Double, Double> {
        val uzun = RPM[kat] ?: (1.5 to 5.0)
        val kisa = 0.03 to 0.10
        val s = shortsOran.coerceIn(0.0, 1.0)
        return (uzun.first * (1 - s) + kisa.first * s) to (uzun.second * (1 - s) + kisa.second * s)
    }

    /** Aylık tahmini gelir (alt, üst) dolar */
    fun aylikGelir(k: NisKanal): Pair<Double, Double> {
        val r = rpm(k.kat, k.shortsOran); val ay = k.gunlukIzl * 30 / 1000
        return ay * r.first to ay * r.second
    }

    /* ---------- Yapay zekâ niş yorumu ---------- */
    private const val YORUM = "You are a YouTube niche analyst helping a beginner who wants to start a faceless channel. Reply in {ui}. " +
        "Channel: \"{0}\". Niche/topic: {1}. Created {2} days ago. Subscribers: {3}. Total views: {4}. Videos: {5}. Shorts share: {6}%. " +
        "Estimated daily views: {7}. Recent video titles: {8}.\n" +
        "Write a short, plain-language analysis with these sections, each starting with an emoji heading on its own line: " +
        "1) What this niche is and why it works now; 2) Saturation verdict (easy / medium / hard to enter) with one-line reason; " +
        "3) Can it be done faceless with free AI tools, and how; 4) How to stand out from this channel; 5) Five concrete video ideas. " +
        "Use '• ' bullets. No markdown symbols like * or #, no tables. Under 260 words."

    /* ---------- Sana uygun mu ---------- */
    private val KOK = Regex("[^\\p{L}0-9]+")
    fun ilgiler(): Set<String> = Ayar.s("nisIlgi").split("|").filter { it.isNotBlank() }.toSet()
    fun ilgiKoy(s: Set<String>) = Ayar.koy("nisIlgi", s.joinToString("|"))

    /** Kullanıcının kanal nişinden ve kanal adından anahtar kelimeler */
    private fun benimKelimeler(): Set<String> =
        (Ayar.nisMetni() + " " + Ayar.kanalAd).lowercase().split(KOK).filter { it.length >= 4 && it !in GENEL }.toSet()
    private val GENEL = setOf("channel", "kanal", "videos", "video", "youtube", "shorts", "short", "daily", "with", "from", "about", "that", "this",
        "official", "studio", "media", "kanalı", "günlük", "için", "ve", "the", "and", "lab", "stats", "tv")

    fun uygunMu(n: NisOlcum, ilgi: Set<String> = ilgiler(), kelimeler: Set<String> = benimKelimeler()): Boolean {
        if (n.konu in ilgi) return true
        val metin = (n.kelime + " " + n.konu).lowercase()
        return kelimeler.any { metin.contains(it) }
    }

    /* ---------- Yapay zekâ: nişe giriş planı ---------- */
    private const val GIRIS = "You are a YouTube growth strategist. Reply in {ui}. A beginner wants to start a faceless channel in the niche \"{0}\" (topic: {1}). " +
        "Data from the last 14 days for this search: the top 50 videos got {2} views; {3}% of those views went to channels younger than 1 year; " +
        "{4} young channels are ranking; median subscribers of ranking channels: {5}; {6} videos got 3x+ more views than their channel's subscribers; Shorts share {7}%. " +
        "Rising channels here: {8}. Breakout video titles: {9}. The user's own channel niche: {10}.\n" +
        "Write, each section starting with an emoji heading on its own line: 1) Verdict: is it worth entering now and why; " +
        "2) The winning format (Shorts or long, length, style, hooks) inferred from the titles; 3) A unique angle to stand out; " +
        "4) How to produce it faceless with free AI tools; 5) Ten ready-to-use English video titles; 6) A simple first-7-days plan. " +
        "Use '• ' bullets. No markdown symbols like * or #, no tables. Under 380 words."

    suspend fun aiGiris(n: NisOlcum, d: NisVeri): String {
        val kanallar = n.kanallar.mapNotNull { d.kanalHarita[it]?.ad }.take(6).joinToString(", ")
        val basliklar = n.videolar.mapNotNull { d.videoHarita[it]?.baslik }.take(6).joinToString(" | ")
        return Gemini.sor(Gemini.istem(GIRIS, n.kelime, n.konu, n.toplamIzl, (n.gencPay * 100).roundToInt(), n.gencKanal, n.medyanAbone, n.patlayan,
            (n.shortsOran * 100).roundToInt(), kanallar.ifBlank { "unknown" }, basliklar.ifBlank { "unknown" }, Ayar.nisMetni().ifBlank { "not set" }), sicaklik = 0.7).trim()
    }

    suspend fun aiYorum(k: NisKanal): String {
        val basliklar = try { YT.sonVideolar("UU" + k.id.drop(2), 12, 360).joinToString(" | ") { it.baslik } } catch (_: Exception) { "" }
        return Gemini.sor(Gemini.istem(YORUM, k.ad, k.konu.ifBlank { "unknown" }, k.yasGun, k.abone, k.izl, k.video,
            (k.shortsOran * 100).roundToInt(), k.gunlukIzl.roundToInt(), basliklar.ifBlank { "unknown" }), sicaklik = 0.6).trim()
    }
}
