package com.benim.kanalkocu.veri

import android.content.Context
import kotlinx.coroutines.async
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/* ---------- Modeller ---------- */
data class Video(
    val id: String, val baslik: String, val aciklama: String, val kanalId: String, val kanalAd: String,
    val yayin: Long, val izl: Long, val beg: Long, val yor: Long, val etiketler: List<String>,
    val sure: Int, val resim: String, val dil: String, val canli: Boolean, val kategori: String
) {
    val saat: Double get() = maxOf(1.0, (System.currentTimeMillis() - yayin) / 3_600_000.0)
    val vph: Double get() = izl / saat
    val etkilesim: Double get() = if (izl > 0) (beg + yor).toDouble() / izl else 0.0
    val kisa: Boolean get() = sure in 1..180
    var kat: Double = 1.0
    var kanalAbone: Long? = null
}

data class Kanal(
    val id: String, val ad: String, val aciklama: String, val ozelAd: String, val resim: String,
    val abone: Long, val aboneGizli: Boolean, val izl: Long, val video: Long, val y: String, val ulke: String,
    val anahtarKelimeler: String, val varsayilanDil: String, val banner: Boolean,
    /** Kanalın açılış günü (yyyy-MM-dd) */
    val acilis: String = ""
)

data class Yorum(
    val id: String, val videoId: String, val yazar: String, val yazarKanal: String, val resim: String,
    val metin: String, val beg: Long, val zaman: Long, val yanitVerenler: List<String>
)

data class Yukleme(val id: String, val baslik: String, val yayin: Long, val resim: String, val gizlilik: String)

/* ---------- Yardımcılar ---------- */
fun tarihOku(s: String?): Long {
    if (s.isNullOrBlank()) return System.currentTimeMillis()
    for (f in listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")) {
        try { return SimpleDateFormat(f, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s)!!.time } catch (_: Exception) {}
    }
    return System.currentTimeMillis()
}

fun sureSn(iso: String?): Int {
    val m = Regex("P(?:(\\d+)D)?T?(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+)S)?").find(iso ?: "") ?: return 0
    val g = m.groupValues.map { it.toIntOrNull() ?: 0 }
    return g[1] * 86400 + g[2] * 3600 + g[3] * 60 + g[4]
}

fun JSONArray?.nesneler(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).mapNotNull { optJSONObject(it) }
fun JSONArray?.metinler(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }

private fun resimSec(t: JSONObject?): String {
    if (t == null) return ""
    for (k in listOf("high", "medium", "default")) t.optJSONObject(k)?.optString("url")?.let { if (it.isNotBlank()) return it }
    return ""
}

fun videoDuzle(v: JSONObject): Video {
    val s = v.optJSONObject("snippet") ?: JSONObject(); val st = v.optJSONObject("statistics") ?: JSONObject()
    val cd = v.optJSONObject("contentDetails") ?: JSONObject()
    val id = v.optJSONObject("id")?.optString("videoId") ?: v.optString("id")
    return Video(
        id, s.optString("title"), s.optString("description"), s.optString("channelId"), s.optString("channelTitle"),
        tarihOku(s.optString("publishedAt")), st.optString("viewCount").toLongOrNull() ?: 0, st.optString("likeCount").toLongOrNull() ?: 0,
        st.optString("commentCount").toLongOrNull() ?: 0, s.optJSONArray("tags").metinler(), sureSn(cd.optString("duration")),
        resimSec(s.optJSONObject("thumbnails")), s.optString("defaultAudioLanguage").ifBlank { s.optString("defaultLanguage") },
        s.optString("liveBroadcastContent", "none") != "none", s.optString("categoryId")
    )
}

fun kanalDuzle(c: JSONObject): Kanal {
    val s = c.optJSONObject("snippet") ?: JSONObject(); val st = c.optJSONObject("statistics") ?: JSONObject()
    val b = c.optJSONObject("brandingSettings")
    val bc = b?.optJSONObject("channel")
    return Kanal(
        c.optString("id"), s.optString("title"), s.optString("description"), s.optString("customUrl"), resimSec(s.optJSONObject("thumbnails")),
        st.optString("subscriberCount").toLongOrNull() ?: 0, st.optBoolean("hiddenSubscriberCount"), st.optString("viewCount").toLongOrNull() ?: 0,
        st.optString("videoCount").toLongOrNull() ?: 0, c.optJSONObject("contentDetails")?.optJSONObject("relatedPlaylists")?.optString("uploads") ?: "",
        s.optString("country"), bc?.optString("keywords") ?: "", s.optString("defaultLanguage").ifBlank { bc?.optString("defaultLanguage") ?: "" },
        !(b?.optJSONObject("image")?.optString("bannerExternalUrl")).isNullOrBlank(),
        s.optString("publishedAt").take(10)
    )
}

/* ---------- Önbellek (bellek + disk) ---------- */
object Onbellek {
    private lateinit var klasor: File
    private val bellek = HashMap<String, Pair<Long, String>>()
    fun baslat(c: Context) { klasor = File(c.cacheDir, "yt").apply { mkdirs() } }
    private fun ad(k: String) = MessageDigest.getInstance("MD5").digest(k.toByteArray()).joinToString("") { "%02x".format(it) }
    fun al(k: String, dk: Int): String? {
        val sinir = System.currentTimeMillis() - dk * 60_000L
        bellek[k]?.let { if (it.first > sinir) return it.second }
        val f = File(klasor, ad(k))
        if (f.exists() && f.lastModified() > sinir) return try { f.readText().also { bellek[k] = f.lastModified() to it } } catch (_: Exception) { null }
        return null
    }
    fun koy(k: String, v: String) {
        bellek[k] = System.currentTimeMillis() to v
        try { if (v.length < 6_000_000) File(klasor, ad(k)).writeText(v) } catch (_: Exception) {}
    }
    fun temizle() { bellek.clear(); klasor.listFiles()?.forEach { it.delete() } }
}

/* ---------- Kota (günlük 10.000 birim, Pasifik gece yarısı) ---------- */
object Kota {
    private fun gun() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("America/Los_Angeles") }.format(System.currentTimeMillis())
    fun ekle(b: Int) {
        val o = Ayar.nesne("kota"); val g = gun()
        val simdi = if (o != null && o.optString("g") == g) o.optInt("b") else 0
        Ayar.nesneKoy("kota", JSONObject().put("g", g).put("b", simdi + b))
    }
    fun kullanilan(): Int { val o = Ayar.nesne("kota"); return if (o != null && o.optString("g") == gun()) o.optInt("b") else 0 }
}

/* ---------- YouTube API ---------- */
object YT {
    lateinit var bag: Context
    private const val TABAN = "https://www.googleapis.com/youtube/v3/"
    private val BIRIM = mapOf("search" to 100, "videos" to 1, "channels" to 1, "playlistItems" to 1, "commentThreads" to 1)
    const val PARCA_KANAL = "snippet,statistics,contentDetails,brandingSettings"

    fun hataCoz(d: Int, metin: String): ApiHata {
        val er = try { JSONObject(metin).optJSONObject("error") } catch (_: Exception) { null }
            ?: return ApiHata(if (d == 0) "ag" else "genel", metin.take(200), d)
        val ayr = er.optJSONArray("details").nesneler().firstOrNull { it.has("reason") }?.optString("reason")
        val genel = er.optJSONArray("errors").nesneler().firstOrNull()?.optString("reason")
        return ApiHata(ayr ?: genel ?: er.optString("status", "genel"), er.optString("message"), d)
    }

    /** YouTube Data API: anahtar varsa anahtarla, yoksa Google izniyle. */
    suspend fun al(yol: String, p: Map<String, Any?>, ttl: Int = 60, jetonla: Boolean = false, hesap: String? = null): JSONObject {
        val anahtar = Ayar.anahtar
        val izin = jetonla || hesap != null || (anahtar.isBlank() && Yetki.varMi())
        if (anahtar.isBlank() && !izin) throw ApiHata("anahtarYok")
        val e = hesap ?: Yetki.eposta()
        val ok = yol + "?" + Ag.sorgu(p) + if (izin) "#j" + (if (jetonla) e + Ayar.hesapId else "") else ""
        if (ttl > 0) Onbellek.al(ok, ttl)?.let { return JSONObject(it) }
        repeat(2) { deneme ->
            var adres = TABAN + yol + "?" + Ag.sorgu(p)
            val bas = HashMap<String, String>()
            if (izin) bas["Authorization"] = "Bearer " + Yetki.al(bag, hesap = e) else adres += "&key=" + Ag.k(anahtar)
            val r = Ag.istek("GET", adres, bas)
            if (r.durum == 200) {
                Kota.ekle(BIRIM[yol] ?: 1)
                if (ttl > 0) Onbellek.koy(ok, r.metin)
                return JSONObject(r.metin)
            }
            if (r.durum == 401 && izin && deneme == 0) { Yetki.unut(); return@repeat }
            throw hataCoz(r.durum, r.metin)
        }
        throw ApiHata("yetki")
    }

    suspend fun analitik(p: Map<String, Any?>, ttl: Int = 120): List<Map<String, Any?>> {
        val ok = "an:" + Ayar.hesapId + Yetki.eposta() + ":" + Ag.sorgu(p)
        val metin = Onbellek.al(ok, ttl) ?: run {
            var m: String? = null
            for (deneme in 0..1) {
                val r = Ag.istek("GET", "https://youtubeanalytics.googleapis.com/v2/reports?" + Ag.sorgu(mapOf("ids" to "channel==MINE") + p),
                    mapOf("Authorization" to "Bearer " + Yetki.al(bag)))
                if (r.durum == 200) { m = r.metin; Onbellek.koy(ok, r.metin); break }
                if (r.durum == 401 && deneme == 0) { Yetki.unut(); continue }
                throw hataCoz(r.durum, r.metin)
            }
            m ?: throw ApiHata("yetki")
        }
        val j = JSONObject(metin)
        val b = j.optJSONArray("columnHeaders").nesneler().map { it.optString("name") }
        val rows = j.optJSONArray("rows") ?: return emptyList()
        return (0 until rows.length()).map { i -> val r = rows.getJSONArray(i); b.indices.associate { b[it] to r.opt(it) } }
    }

    suspend fun kanallar(idler: List<String>, ttl: Int = 360): List<Kanal> {
        val out = ArrayList<Kanal>()
        idler.distinct().chunked(50).forEach { p ->
            al("channels", mapOf("part" to PARCA_KANAL, "id" to p.joinToString(","), "maxResults" to 50), ttl).optJSONArray("items").nesneler().forEach { out.add(kanalDuzle(it)) }
        }
        return out
    }

    suspend fun videolar(idler: List<String>, ttl: Int = 30): List<Video> {
        val out = ArrayList<Video>()
        idler.distinct().chunked(50).forEach { p ->
            al("videos", mapOf("part" to "snippet,statistics,contentDetails", "id" to p.joinToString(","), "maxResults" to 50), ttl).optJSONArray("items").nesneler().forEach { out.add(videoDuzle(it)) }
        }
        return out
    }

    fun videoIdBul(g: String): String? {
        val s = g.trim()
        return Regex("(?:v=|youtu\\.be/|shorts/|live/|embed/)([\\w-]{11})").find(s)?.groupValues?.get(1)
            ?: Regex("^([\\w-]{11})$").find(s)?.groupValues?.get(1)
    }

    /** Bağlantı, @kullanıcıadı, kanal kimliği ya da isimden kanal */
    suspend fun kanalBul(girdi: String): Kanal {
        var g = girdi.trim()
        if (g.isEmpty()) throw ApiHata("bulunamadi")
        (Regex("channel/(UC[\\w-]{22})").find(g) ?: Regex("^(UC[\\w-]{22})$").find(g))?.let { m ->
            return kanallar(listOf(m.groupValues[1])).firstOrNull() ?: throw ApiHata("bulunamadi")
        }
        (Regex("youtube\\.com/(@[^/?#\\s]+)").find(g) ?: Regex("^(@[^/?#\\s]+)$").find(g))?.let { m ->
            al("channels", mapOf("part" to PARCA_KANAL, "forHandle" to java.net.URLDecoder.decode(m.groupValues[1], "UTF-8")), 1440)
                .optJSONArray("items").nesneler().firstOrNull()?.let { return kanalDuzle(it) }
        }
        Regex("youtube\\.com/(?:c|user)/([^/?#\\s]+)").find(g)?.let { m ->
            al("channels", mapOf("part" to PARCA_KANAL, "forUsername" to m.groupValues[1]), 1440).optJSONArray("items").nesneler().firstOrNull()?.let { return kanalDuzle(it) }
            g = m.groupValues[1]
        }
        videoIdBul(g)?.let { id -> videolar(listOf(id)).firstOrNull()?.let { v -> kanallar(listOf(v.kanalId)).firstOrNull()?.let { return it } } }
        if (Regex("^[\\w.-]{3,30}$").matches(g)) {
            al("channels", mapOf("part" to PARCA_KANAL, "forHandle" to "@$g"), 1440).optJSONArray("items").nesneler().firstOrNull()?.let { return kanalDuzle(it) }
        }
        val s = al("search", mapOf("part" to "snippet", "type" to "channel", "q" to g, "maxResults" to 1), 1440)
        val id = s.optJSONArray("items").nesneler().firstOrNull()?.optJSONObject("id")?.optString("channelId") ?: throw ApiHata("bulunamadi")
        return kanallar(listOf(id)).firstOrNull() ?: throw ApiHata("bulunamadi")
    }

    suspend fun kanalim(ttl: Int = 60): Kanal? {
        if (Ayar.kanal.isBlank() && Ayar.googleBagli) {
            try {
                al("channels", mapOf("part" to PARCA_KANAL, "mine" to "true"), 0, true).optJSONArray("items").nesneler().firstOrNull()?.let {
                    val k = kanalDuzle(it); Ayar.kanal = k.id; Ayar.kanalAd = k.ad; return k
                }
            } catch (_: Exception) {}
        }
        if (Ayar.kanal.isBlank()) return null
        return kanallar(listOf(Ayar.kanal), ttl).firstOrNull()
    }

    suspend fun sonVideolar(yukleme: String, adet: Int = 30, ttl: Int = 30): List<Video> {
        val idler = ArrayList<String>(); var sayfa: String? = null
        while (idler.size < adet) {
            val j = al("playlistItems", mapOf("part" to "contentDetails", "playlistId" to yukleme, "maxResults" to minOf(50, adet - idler.size), "pageToken" to sayfa), ttl)
            j.optJSONArray("items").nesneler().forEach { idler.add(it.optJSONObject("contentDetails")?.optString("videoId") ?: "") }
            sayfa = j.optString("nextPageToken").ifBlank { null } ?: break
        }
        return if (idler.isEmpty()) emptyList() else videolar(idler.filter { it.isNotBlank() }, ttl).sortedByDescending { it.yayin }
    }

    data class Arama(val videolar: List<Video>, val toplam: Long)

    suspend fun ara(q: String, bolge: String? = null, siralama: String = "relevance", adet: Int = 25, sure: String? = null, sonra: String? = null, dil: String? = null): Arama {
        val j = al("search", mapOf("part" to "snippet", "type" to "video", "q" to q, "maxResults" to adet, "order" to siralama,
            "regionCode" to bolge?.takeIf { it != "GLOBAL" }, "relevanceLanguage" to dil, "videoDuration" to sure, "publishedAfter" to sonra), 360)
        val idler = j.optJSONArray("items").nesneler().mapNotNull { it.optJSONObject("id")?.optString("videoId") }.filter { it.isNotBlank() }
        val v = if (idler.isEmpty()) emptyList() else videolar(idler, 120)
        val sira = idler.withIndex().associate { it.value to it.index }
        return Arama(v.sortedBy { sira[it.id] ?: 99 }, j.optJSONObject("pageInfo")?.optLong("totalResults") ?: 0)
    }

    suspend fun populer(bolge: String, kategori: String?, adet: Int = 50): List<Video> {
        val p = mutableMapOf<String, Any?>("part" to "snippet,statistics,contentDetails", "chart" to "mostPopular", "regionCode" to bolge, "maxResults" to adet, "videoCategoryId" to kategori?.ifBlank { null })
        val j = try { al("videos", p, 90) } catch (e: ApiHata) { if (kategori.isNullOrBlank()) throw e; p["videoCategoryId"] = null; al("videos", p, 90) }
        return j.optJSONArray("items").nesneler().map { videoDuzle(it) }
    }

    suspend fun yorumlar(videoId: String, adet: Int = 100): List<Yorum> {
        val j = al("commentThreads", mapOf("part" to "snippet,replies", "videoId" to videoId, "maxResults" to minOf(100, adet), "order" to "time", "textFormat" to "plainText"), 20)
        return j.optJSONArray("items").nesneler().map { c ->
            val sn = c.optJSONObject("snippet")!!; val s = sn.optJSONObject("topLevelComment")!!.optJSONObject("snippet")!!
            Yorum(c.optString("id"), videoId, s.optString("authorDisplayName"), s.optJSONObject("authorChannelId")?.optString("value") ?: "",
                s.optString("authorProfileImageUrl"), s.optString("textDisplay").ifBlank { s.optString("textOriginal") }, s.optLong("likeCount"),
                tarihOku(s.optString("publishedAt")),
                c.optJSONObject("replies")?.optJSONArray("comments").nesneler().map { it.optJSONObject("snippet")?.optJSONObject("authorChannelId")?.optString("value") ?: "" })
        }
    }

    /** Sahibi olarak son yüklemeler (gizliler dahil) */
    suspend fun sonYuklemelerim(adet: Int = 10): List<Yukleme> {
        val kn = kanalim(0) ?: throw ApiHata("bulunamadi")
        val j = al("playlistItems", mapOf("part" to "snippet,status,contentDetails", "playlistId" to kn.y, "maxResults" to adet), 0, true)
        return j.optJSONArray("items").nesneler().map {
            val s = it.optJSONObject("snippet")!!; val cd = it.optJSONObject("contentDetails")!!
            Yukleme(cd.optString("videoId"), s.optString("title"), tarihOku(cd.optString("videoPublishedAt").ifBlank { s.optString("publishedAt") }),
                resimSec(s.optJSONObject("thumbnails")), it.optJSONObject("status")?.optString("privacyStatus") ?: "")
        }
    }

    /** Videonun başlık / açıklama / etiket / çevirilerini yazar */
    suspend fun videoyaYaz(id: String, baslik: String, aciklama: String, etiketler: List<String>, dil: String, ceviriler: List<Triple<String, String, String>>): String {
        val v = al("videos", mapOf("part" to "snippet,localizations,status", "id" to id), 0, true).optJSONArray("items").nesneler().firstOrNull() ?: throw ApiHata("bulunamadi")
        val sn = v.optJSONObject("snippet")!!
        val yeni = JSONObject().put("title", baslik.take(100)).put("description", aciklama.take(4900))
            .put("tags", JSONArray(Puan.etiketSigdir(etiketler, 480))).put("categoryId", sn.optString("categoryId").ifBlank { "28" })
            .put("defaultLanguage", dil).put("defaultAudioLanguage", sn.optString("defaultAudioLanguage").ifBlank { dil })
        val govde = JSONObject().put("id", id).put("snippet", yeni)
        var parca = "snippet"
        val cev = ceviriler.filter { it.first.isNotBlank() && it.first != dil && (it.second.isNotBlank() || it.third.isNotBlank()) }
        if (cev.isNotEmpty()) {
            val lok = v.optJSONObject("localizations") ?: JSONObject()
            cev.forEach { lok.put(it.first, JSONObject().put("title", it.second.ifBlank { baslik }.take(100)).put("description", it.third.take(4900))) }
            govde.put("localizations", lok); parca += ",localizations"
        }
        for (deneme in 0..1) {
            val r = Ag.istek("PUT", TABAN + "videos?part=" + parca, mapOf("Authorization" to "Bearer " + Yetki.al(bag), "Content-Type" to "application/json"), govde.toString())
            if (r.durum == 200) { Kota.ekle(50); return v.optJSONObject("status")?.optString("privacyStatus") ?: "" }
            if (r.durum == 401 && deneme == 0) { Yetki.unut(); continue }
            if (r.durum == 403 && Regex("insufficient|scope", RegexOption.IGNORE_CASE).containsMatchIn(r.metin)) throw ApiHata("yetki", "yeni izin")
            throw hataCoz(r.durum, r.metin)
        }
        throw ApiHata("yetki")
    }

    /** Videoya özel kapak (thumbnail) yükler. Hesabın telefonla doğrulanmış olması gerekir. */
    suspend fun kapakYukle(id: String, jpeg: ByteArray) {
        for (deneme in 0..1) {
            val r = Ag.istekBayt("https://www.googleapis.com/upload/youtube/v3/thumbnails/set?uploadType=media&videoId=" + Ag.k(id),
                mapOf("Authorization" to "Bearer " + Yetki.al(bag), "Content-Type" to "image/jpeg"), jpeg)
            if (r.durum == 200) { Kota.ekle(50); return }
            if (r.durum == 401 && deneme == 0) { Yetki.unut(); continue }
            val h = hataCoz(r.durum, r.metin)
            if (r.durum == 403 && Regex("thumbnail|custom|permission", RegexOption.IGNORE_CASE).containsMatchIn(r.metin + h.message)) throw ApiHata("kapakIzin", h.message, 403)
            throw h
        }
        throw ApiHata("yetki")
    }

    /* ---------- Arama önerileri (ücretsiz) ---------- */
    suspend fun oneriler(q: String, dil: String? = null, bolge: String? = null): List<String> {
        val s = q.trim(); if (s.isEmpty()) return emptyList()
        val hl = dil ?: Ayar.icerikDili; val gl = (bolge?.takeIf { it != "GLOBAL" } ?: "US").lowercase()
        val ok = "sg:$hl$gl:" + s.lowercase()
        Onbellek.al(ok, 720)?.let { return JSONArray(it).metinler() }
        val r = Ag.istek("GET", "https://suggestqueries.google.com/complete/search?" + Ag.sorgu(mapOf("client" to "firefox", "ds" to "yt", "hl" to hl, "gl" to gl, "q" to s)))
        if (r.durum != 200) throw ApiHata("ag")
        val l = try {
            val m = r.metin.trim()
            val j = if (m.startsWith("[")) JSONArray(m) else JSONArray(m.substring(m.indexOf('(') + 1, m.lastIndexOf(')')))
            j.optJSONArray(1).let { a -> if (a == null) emptyList() else (0 until a.length()).map { i -> a.opt(i).let { x -> if (x is JSONArray) x.optString(0) else x.toString() } } }
        } catch (_: Exception) { emptyList() }
        Onbellek.koy(ok, JSONArray(l).toString())
        return l
    }

    data class Genis(val ilgili: List<Pair<String, Int>>, val dogrudan: List<String>, val kendiSirasi: Int)

    suspend fun oneriGenislet(q: String, dil: String? = null, bolge: String? = null, ekler: List<String>? = null): Genis = kotlinx.coroutines.coroutineScope {
        val tohum = mutableListOf(q)
        (ekler ?: listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "k", "m", "n", "p", "r", "s", "t", "w")).forEach { if (it.isNotBlank()) tohum.add("$q $it") }
        if ((dil ?: Ayar.icerikDili) == "en") listOf("how ", "what if ", "why ", "best ").forEach { tohum.add(it + q) }
        val sonuc = tohum.map { t -> async { try { oneriler(t, dil, bolge) } catch (_: Exception) { emptyList() } } }.map { it.await() }
        val skor = LinkedHashMap<String, Int>()
        sonuc.forEachIndexed { ti, l -> l.forEachIndexed { i, s -> val k = s.lowercase().trim(); if (k != q.lowercase()) skor[k] = (skor[k] ?: 0) + (if (ti == 0) 3 else 1) * (10 - minOf(9, i)) } }
        val tam = sonuc.firstOrNull() ?: emptyList()
        Genis(skor.entries.sortedByDescending { it.value }.take(60).map { it.key to it.value }, tam, tam.indexOfFirst { it.lowercase().trim() == q.lowercase().trim() })
    }

    /* ---------- Günlük anlık görüntü (büyüme grafiği) ---------- */
    data class Anlik(val g: String, val a: Long, val i: Long, val v: Long)
    fun anliklar(): List<Anlik> = Ayar.nesneListesi("anlik").map { Anlik(it.optString("g"), it.optLong("a"), it.optLong("i"), it.optLong("v")) }
    fun anlikEkle(k: Kanal) = anlikEkle(k.abone, k.izl, k.video)
    fun anlikEkle(abone: Long, izl: Long, video: Long) {
        val l = Ayar.nesneListesi("anlik").toMutableList()
        val g = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(System.currentTimeMillis())
        if (l.isNotEmpty() && l.last().optString("g") == g) l.removeAt(l.size - 1)
        l.add(JSONObject().put("g", g).put("a", abone).put("i", izl).put("v", video))
        Ayar.nesneListesiKoy("anlik", l.takeLast(730))
    }
}
