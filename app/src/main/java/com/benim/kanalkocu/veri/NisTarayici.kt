package com.benim.kanalkocu.veri

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.benim.kanalkocu.R
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Niş taramasının telefonda çalışan sürümü (tarayici/nis_tara.py ile aynı mantık).
 * Kullanıcının kendi Google girişi ya da API anahtarıyla çalışır; GitHub gizlisi gerekmez.
 * Sonuç uygulamanın dosyalarına (nis_yerel.json) yazılır, Nis.veritabani() bunu da okur.
 */
object NisTarayici {
    private const val DOSYA = "nis_yerel.json"
    private const val EN_COK_KANAL = 1500
    private const val EN_COK_VIDEO = 300
    private const val EN_COK_KESIF = 200
    private const val GECMIS = 45
    private const val KOTA_TAVAN = 9300

    fun dosya(c: Context) = File(c.filesDir, DOSYA)
    fun oku(c: Context): String? = dosya(c).takeIf { it.exists() && it.length() > 10 }?.readText()

    /** Son yerel taramanın zamanı (ms), yoksa 0 */
    fun sonTarama(c: Context): Long = try { oku(c)?.let { tarihOku(JSONObject(it).optString("guncel")) } ?: 0L } catch (_: Exception) { 0L }

    private fun gunB() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
    private fun fark(a: String, b: String): Int = try { ((gunB().parse(b)!!.time - gunB().parse(a)!!.time) / 86_400_000L).toInt() } catch (_: Exception) { 9999 }

    private fun tohumlar(c: Context): List<Pair<String, String>> {
        val metin = try { c.assets.open("tohumlar.txt").bufferedReader().readText() } catch (_: Exception) { "" }
        val l = ArrayList<Pair<String, String>>()
        metin.lines().forEach { s ->
            val t = s.trim()
            if (t.isEmpty() || t.startsWith("#") || ':' !in t) return@forEach
            val konu = t.substringBefore(':').trim()
            t.substringAfter(':').split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.forEach { l.add(konu to it) }
        }
        return l
    }

    /* ---------- Başlıklardan niş öbeği çıkarma ---------- */
    private val DURAK = ("a an the and or but if of to in on at by for from with without into onto over under about after before " +
        "is are was were be been being am do does did done have has had having i me my we our you your he she it its " +
        "they them their this that these those what which who whom whose why how when where there here than then so too " +
        "very can could will would should may might must just not no yes all any some more most less many much each every " +
        "one two three four five six seven eight nine ten first last new old best top worst full part ep episode season " +
        "video videos shorts short official music live stream vs versus feat ft today day days week year years " +
        "month time times real really ever never always only even still also like get got make made makes " +
        "go goes went see seen watch look looks need want wants know think come comes came take takes way ways thing things " +
        "world life people man men woman women guy guys kid kids boy girl amp quot reaction reacts react trailer teaser subscribe " +
        "compilation edit edits moments clip clips shortsfeed viral trending fyp foryou tiktok youtube omg wow lol funny tiny huge " +
        "big small biggest smallest don explained explain explains seconds second minutes minute hours hour ending insane crazy " +
        "amazing incredible shocking").split(" ").toSet()

    private fun obekler(baslik: String): Set<String> {
        var b = baslik.lowercase()
        b = b.replace(Regex("#\\w+"), " | ").replace(Regex("[^a-z' ]+"), " | ")
        val parcalar = ArrayList<List<String>>(); var cur = ArrayList<String>()
        for (w0 in b.split(Regex("\\s+"))) {
            val w = w0.trim('\'')
            if (w.isEmpty()) continue
            if (w == "|" || w in DURAK || w.length < 3) { if (cur.isNotEmpty()) parcalar.add(cur); cur = ArrayList() } else cur.add(w)
        }
        if (cur.isNotEmpty()) parcalar.add(cur)
        val s = HashSet<String>()
        for (p in parcalar) for (n in 2..3) for (i in 0..p.size - n) s.add(p.subList(i, i + n).joinToString(" "))
        return s
    }

    private fun kanalPuani(k: JSONObject, gun: String) {
        val yas = max(1, fark(k.optString("ac"), gun))
        val g = k.optJSONArray("g") ?: JSONArray()
        var ga: Double? = null; var gi: Double? = null
        if (g.length() >= 2) {
            val ilk = g.getJSONArray(0); val son = g.getJSONArray(g.length() - 1)
            val d = fark(ilk.optString(0), son.optString(0))
            if (d in 1..9998) { ga = max(0.0, (son.optLong(1) - ilk.optLong(1)).toDouble() / d); gi = max(0.0, (son.optLong(2) - ilk.optLong(2)).toDouble() / d) }
        }
        if (ga == null || gi == null) { ga = k.optLong("a").toDouble() / yas; gi = k.optLong("i").toDouble() / yas }
        k.put("ga", (ga * 10).roundToInt() / 10.0).put("gi", gi.roundToInt())
        k.put("p", Nis.puanla(k.optLong("a"), k.optLong("i"), k.optLong("v"), yas, gi))
    }

    private fun nisPuani(ti: Long, gp: Double, px: Int, ma: Long): Int {
        val talep = min(1.0, log10(1.0 + ti) / 7.5)
        val firsat = min(1.0, gp / 0.5)
        val patlama = min(1.0, px / 10.0)
        val rekabet = 1 - min(1.0, log10(1.0 + ma) / 6)
        return (100 * (0.30 * talep + 0.35 * firsat + 0.15 * patlama + 0.20 * rekabet)).roundToInt()
    }

    private fun JSONArray?.liste(): List<JSONObject> = this.nesneler()

    /**
     * Taramayı çalıştırır. Dönen değer: (ölçülen niş sayısı, yeni keşifler)
     * @param arama en fazla kaç arama (100 birim) yapılacağı
     */
    suspend fun tara(c: Context, arama: Int = 25, ilerleme: (Int, Int) -> Unit = { _, _ -> }): Pair<Int, List<String>> {
        val bosKota = KOTA_TAVAN - Kota.kullanilan()
        val aramaSay = min(arama, (bosKota - 300) / 100)
        if (aramaSay < 3) throw ApiHata("quotaExceeded")
        val gun = gunB().format(System.currentTimeMillis())
        val tohum = tohumlar(c).toMutableList()
        // Kullanıcının kendi nişi de her gece aranır
        Ayar.nisMetni().trim().lowercase().takeIf { it.length >= 3 && it.length <= 40 }?.let { tohum.add(0, "★ Me" to it) }
        val tohumSet = tohum.map { it.second }.toSet()

        val eski = try { oku(c)?.let { JSONObject(it) } } catch (_: Exception) { null } ?: JSONObject()
        val kanallar = LinkedHashMap<String, JSONObject>().apply { eski.optJSONArray("kanallar").liste().forEach { put(it.optString("id"), it) } }
        val eskiVid = LinkedHashMap<String, JSONObject>().apply { eski.optJSONArray("videolar").liste().forEach { put(it.optString("id"), it) } }
        val nisler = LinkedHashMap<String, JSONObject>().apply { eski.optJSONArray("nisler").liste().forEach { put(it.optString("k"), it) } }
        val kesif = LinkedHashMap<String, JSONObject>().apply { (eski.opt("kesif") as? JSONArray).liste().forEach { put(it.optString("k"), it) } }
        val tur = eski.optInt("tur")

        // 1) Aranacaklar: yeni keşifler, eski keşiflerin yeniden ölçümü, kalanı konu listesinden sırayla
        val secilen = ArrayList<Triple<String, String, Boolean>>()
        val kesifPayi = aramaSay * 11 / 20
        kesif.values.filter { it.optString("olc").isEmpty() }.sortedByDescending { it.optDouble("on") }.take(kesifPayi * 2 / 3)
            .forEach { secilen.add(Triple(it.optString("t"), it.optString("k"), true)) }
        kesif.values.filter { it.optString("olc").isNotEmpty() && fark(it.optString("olc"), gun) >= 3 }
            .sortedByDescending { nisler[it.optString("k")]?.optInt("p") ?: 0 }
            .forEach { if (secilen.size < kesifPayi) secilen.add(Triple(it.optString("t"), it.optString("k"), true)) }
        val kalan = aramaSay - secilen.size
        if (tohum.isNotEmpty()) {
            val bas = (tur * 20) % tohum.size
            val alinan = HashSet<String>()
            // "★ Me" her zaman ilk sırada
            tohum.firstOrNull { it.first == "★ Me" }?.let { secilen.add(Triple(it.first, it.second, false)); alinan.add(it.second) }
            var i = 0
            while (secilen.size < aramaSay && i < tohum.size && kalan > 0) {
                val t = tohum[(bas + i) % tohum.size]; i++
                if (t.second in alinan) continue
                secilen.add(Triple(t.first, t.second, false)); alinan.add(t.second)
            }
        }

        val sonra = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(System.currentTimeMillis() - 14 * 86_400_000L)
        val videoKonu = LinkedHashMap<String, String>()
        val aramaSonuc = HashMap<String, List<String>>()
        val aranan = ArrayList<Triple<String, String, Boolean>>()
        val toplamAdim = secilen.size + 2
        for ((sira, s) in secilen.withIndex()) {
            ilerleme(sira, toplamAdim)
            val j = try {
                YT.al("search", mapOf("part" to "snippet", "type" to "video", "q" to s.second, "order" to "viewCount", "maxResults" to 50,
                    "publishedAfter" to sonra, "relevanceLanguage" to "en", "regionCode" to "US"), 0)
            } catch (e: ApiHata) {
                if (e.kod.contains("quota", true) || e.kod.contains("Limit", true)) break else continue
            }
            val idler = j.optJSONArray("items").liste().mapNotNull { it.optJSONObject("id")?.optString("videoId") }.filter { it.isNotBlank() }
            aramaSonuc[s.second] = idler; aranan.add(s)
            idler.forEach { if (it !in videoKonu) videoKonu[it] = s.first }
        }
        if (aranan.isEmpty()) throw ApiHata("quotaExceeded")
        ilerleme(secilen.size, toplamAdim)

        // Video ayrıntıları (50'lik grup başı 1 birim)
        val vIdler = (videoKonu.keys + eskiVid.keys).distinct()
        val yeniV = LinkedHashMap<String, JSONObject>()
        try {
            YT.videolar(vIdler, 0).forEach { v ->
                yeniV[v.id] = JSONObject().put("id", v.id).put("b", v.baslik).put("k", v.kanalId).put("ka", v.kanalAd)
                    .put("y", gunB().format(v.yayin)).put("i", v.izl).put("s", v.sure).put("c", v.kategori)
                    .put("t", videoKonu[v.id] ?: eskiVid[v.id]?.optString("t") ?: "")
            }
        } catch (_: Exception) {}

        // 2) Kanallar
        val kanalKonu = HashMap<String, String>(); val kanalKat = HashMap<String, MutableList<Pair<String, Int>>>()
        yeniV.values.forEach { v ->
            if (v.optString("t").isNotEmpty() && v.optString("k") !in kanalKonu) kanalKonu[v.optString("k")] = v.optString("t")
            kanalKat.getOrPut(v.optString("k")) { ArrayList() }.add(v.optString("c") to v.optInt("s"))
        }
        val bilgi = HashMap<String, Kanal>()
        try { YT.kanallar((kanalKat.keys + kanallar.keys).toList(), 0).forEach { bilgi[it.id] = it } } catch (_: Exception) {}
        ilerleme(secilen.size + 1, toplamAdim)

        for ((kid, b) in bilgi) {
            val yas = fark(b.acilis, gun)
            val abone = if (b.aboneGizli) 0L else b.abone
            val var_ = kid in kanallar
            if (!var_ && !(yas <= 730 && b.video >= 3 && b.izl >= 50_000 && (abone >= 500 || abone == 0L))) continue
            val k = kanallar[kid] ?: JSONObject().put("id", kid).put("ilk", gun).put("g", JSONArray()).put("t", "").put("c", "").put("sk", 0)
            k.put("ad", b.ad).put("r", b.resim).put("u", b.ulke).put("ac", b.acilis).put("a", abone).put("i", b.izl).put("v", b.video)
            if (k.optString("t").isEmpty()) kanalKonu[kid]?.let { k.put("t", it) }
            kanalKat[kid]?.takeIf { it.isNotEmpty() }?.let { ornek ->
                ornek.map { it.first }.filter { it.isNotEmpty() }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.let { k.put("c", it.key) }
                k.put("sk", (ornek.count { it.second in 1..180 }.toDouble() / ornek.size * 100).roundToInt() / 100.0)
            }
            val g = JSONArray(); val eg = k.optJSONArray("g") ?: JSONArray()
            val gl = (0 until eg.length()).map { eg.getJSONArray(it) }.filter { it.optString(0) != gun }.takeLast(GECMIS - 1)
            gl.forEach { g.put(it) }; g.put(JSONArray().put(gun).put(abone).put(b.izl))
            k.put("g", g).put("s", gun)
            kanalPuani(k, gun)
            kanallar[kid] = k
        }
        val liste = kanallar.values.filter { fark(it.optString("s", gun), gun) <= 21 }
            .sortedWith(compareByDescending<JSONObject> { it.optInt("p") }.thenByDescending { it.optLong("gi") }).take(EN_COK_KANAL)
        val listeId = liste.map { it.optString("id") }.toSet()

        // 3) Patlayan videolar
        val abone = HashMap<String, Long>()
        bilgi.forEach { (k, b) -> abone[k] = if (b.aboneGizli) 0 else b.abone }
        liste.forEach { if (it.optString("id") !in abone) abone[it.optString("id")] = it.optLong("a") }
        val videolar = yeniV.values.mapNotNull { v ->
            val a = abone[v.optString("k")] ?: return@mapNotNull null
            if (a == 0L || fark(v.optString("y"), gun) > 30 || v.optLong("i") < 30_000) return@mapNotNull null
            val kat = v.optLong("i").toDouble() / max(200L, a)
            if (kat < 3) null else v.put("a", a).put("x", (kat * 10).roundToInt() / 10.0)
        }.sortedByDescending { it.optDouble("x") * log10(10.0 + it.optLong("i")) }.take(EN_COK_VIDEO)
        val videoId = videolar.map { it.optString("id") }.toSet()

        // 4) Nişleri ölç
        for ((konu, kelime, kesifmi) in aranan) {
            val vs = aramaSonuc[kelime].orEmpty().mapNotNull { yeniV[it] }
            if (vs.isEmpty()) continue
            val ti = vs.sumOf { it.optLong("i") }
            val genc = vs.filter { v -> bilgi[v.optString("k")]?.let { fark(it.acilis, gun) <= 365 } == true }
            val gp = if (ti > 0) genc.sumOf { it.optLong("i") }.toDouble() / ti else 0.0
            val kids = vs.map { it.optString("k") }.distinct()
            val abl = kids.mapNotNull { abone[it]?.takeIf { a -> a > 0 }?.toDouble() }
            val ma = Puan.medyan(abl).toLong()
            val px = vs.count { v -> (abone[v.optString("k")] ?: 0L).let { a -> a > 0 && v.optLong("i").toDouble() / max(200L, a) >= 3 } }
            val kats = vs.map { it.optString("c") }.filter { it.isNotEmpty() }
            val gencKanal = genc.sortedByDescending { it.optLong("i") }.map { it.optString("k") }.distinct()
            val o = JSONObject().put("k", kelime).put("t", konu).put("y", if (kesifmi) 1 else 0).put("olc", gun)
                .put("ti", ti).put("gp", (gp * 1000).roundToInt() / 1000.0).put("yk", gencKanal.size).put("ma", ma).put("px", px)
                .put("sk", (vs.count { it.optInt("s") in 1..180 }.toDouble() / vs.size * 100).roundToInt() / 100.0)
                .put("c", kats.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: "")
                .put("kn", JSONArray(gencKanal.filter { it in listeId }.take(8)))
                .put("vd", JSONArray(vs.sortedByDescending { it.optLong("i") }.map { it.optString("id") }.filter { it in videoId }.take(6)))
            o.put("p", nisPuani(ti, gp, px, ma))
            val onceki = nisler[kelime]
            if (onceki != null && onceki.optString("olc") != gun) o.put("op", onceki.optInt("p", o.optInt("p")))
            else if (onceki != null && onceki.has("op")) o.put("op", onceki.optInt("op"))
            o.put("ilk", onceki?.optString("ilk")?.ifEmpty { null } ?: gun)
            nisler[kelime] = o
            kesif[kelime]?.let { it.put("olc", gun).put("n", it.optInt("n") + 1) }
        }

        // 5) Yeni nişleri keşfet
        val bilinen = HashSet<String>().apply { addAll(tohumSet); addAll(kesif.keys); addAll(nisler.keys) }
        val say = HashMap<String, Double>(); val kanalSay = HashMap<String, MutableSet<String>>(); val konuSay = HashMap<String, MutableMap<String, Int>>()
        yeniV.values.forEach { v ->
            if (v.optString("k") !in listeId && v.optString("id") !in videoId) return@forEach
            val ag = log10(10.0 + v.optLong("i"))
            obekler(v.optString("b")).forEach { ob ->
                say[ob] = (say[ob] ?: 0.0) + ag
                kanalSay.getOrPut(ob) { HashSet() }.add(v.optString("k"))
                v.optString("t").takeIf { it.isNotEmpty() }?.let { t -> val m = konuSay.getOrPut(ob) { HashMap() }; m[t] = (m[t] ?: 0) + 1 }
            }
        }
        val yeniKesif = ArrayList<String>()
        say.entries.filter { (kanalSay[it.key]?.size ?: 0) >= 3 && it.key !in bilinen }.sortedByDescending { it.value }.forEach { (ob, s) ->
            if (yeniKesif.size >= 12) return@forEach
            if (bilinen.any { it.length > 4 && (ob.contains(it) || it.contains(ob)) }) return@forEach
            val konu = konuSay[ob]?.maxByOrNull { it.value }?.key ?: "Discovered"
            kesif[ob] = JSONObject().put("k", ob).put("t", konu).put("kay", "baslik").put("ek", gun).put("on", (s * 10).roundToInt() / 10.0)
            bilinen.add(ob); yeniKesif.add(ob)
        }
        var oneriSay = 0
        for (nn in nisler.values.sortedByDescending { it.optInt("p") }.take(6)) {
            if (oneriSay >= 8) break
            val l = try { YT.oneriler(nn.optString("k"), "en", "US") } catch (_: Exception) { emptyList() }
            for (s0 in l.take(6)) {
                val s = s0.trim().lowercase()
                if (oneriSay >= 8 || s in bilinen || s.length > 40 || s.split(" ").size > 4 || !Regex("[a-z0-9' ]+").matches(s)) continue
                kesif[s] = JSONObject().put("k", s).put("t", nn.optString("t")).put("kay", "oneri").put("ek", gun).put("on", nn.optInt("p") / 10.0)
                bilinen.add(s); oneriSay++
            }
        }
        // Zayıfları ayıkla
        kesif.keys.toList().forEach { k ->
            val x = kesif[k]!!; val p = nisler[k]?.optInt("p") ?: 0
            if ((x.optInt("n") >= 2 && p < 35) || (x.optString("olc").isEmpty() && fark(x.optString("ek", gun), gun) > 10)) kesif.remove(k)
        }
        val kesifSon = kesif.values.sortedByDescending { nisler[it.optString("k")]?.optInt("p")?.toDouble() ?: it.optDouble("on") }.take(EN_COK_KESIF)
        val nislerSon = nisler.values.filter { fark(it.optString("olc", gun), gun) <= 21 }.sortedByDescending { it.optInt("p") }

        val cikti = JSONObject().put("surum", 2).put("yerel", true).put("tur", tur + 1)
            .put("guncel", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(System.currentTimeMillis()))
            .put("konular", JSONArray(tohum.map { it.first }.distinct()))
            .put("kanallar", JSONArray(liste)).put("videolar", JSONArray(videolar))
            .put("nisler", JSONArray(nislerSon)).put("kesif", JSONArray(kesifSon))
        val gecici = File(c.filesDir, "$DOSYA.tmp")
        gecici.writeText(cikti.toString()); gecici.renameTo(dosya(c))
        ilerleme(toplamAdim, toplamAdim)
        return nislerSon.size to (yeniKesif + kesifSon.filter { it.optString("ek") == gun && it.optString("kay") == "oneri" }.map { it.optString("k") })
    }
}

/** Her gece telefonda niş taraması (GitHub veritabanı yoksa ya da eskiyse) */
class NisIsci(c: Context, p: WorkerParameters) : CoroutineWorker(c, p) {
    companion object {
        private const val AD = "nis-tarayici"
        fun planla(c: Context) = WorkManager.getInstance(c).enqueueUniquePeriodicWork(AD, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<NisIsci>(24, TimeUnit.HOURS, 4, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build()).build())
    }

    override suspend fun doWork(): Result {
        val c = applicationContext
        Ayar.baslat(c); Onbellek.baslat(c); Ag.hazirla(c); YT.bag = c
        if (!Ayar.hazir() || !Ayar.b("nisOtoTara", true)) return Result.success()
        if (System.currentTimeMillis() - NisTarayici.sonTarama(c) < 18 * 3_600_000L) return Result.success()
        // Paylaşılan (GitHub) veritabanı tazeyse telefonu yorma
        try { Nis.uzak()?.let { if (System.currentTimeMillis() - it.guncel < 36 * 3_600_000L) return Result.success() } } catch (_: Exception) {}
        if (Ayar.anahtar.isBlank()) try { Yetki.al(c, false) } catch (_: Exception) { return Result.success() }
        return try {
            val (_, yeni) = NisTarayici.tara(c)
            if (yeni.isNotEmpty())
                Bekci.bildir(c, 7301, c.getString(R.string.n_bildirimBaslik, yeni.size), yeni.take(4).joinToString(" · ") { w -> w.split(" ").joinToString(" ") { it.replaceFirstChar(Char::uppercase) } }, "nis")
            Result.success()
        } catch (_: Exception) { Result.retry() }
    }
}
