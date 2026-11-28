package com.benim.kanalkocu.veri

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** Gemini: metin ve video analizi. Açık modeller Google'a sorulur; en yeni "flash" kullanılır. */
object Gemini {
    private const val TABAN = "https://generativelanguage.googleapis.com/"
    private val DIL_ADI = mapOf("tr" to "Turkish", "en" to "English", "ru" to "Russian", "uz" to "Uzbek (Latin)", "zh" to "Simplified Chinese", "ko" to "Korean")

    /** İstemdeki {0}.. ve {ui} yerine değerleri koyar */
    fun istem(sablon: String, vararg a: Any?): String {
        var s = sablon.replace("{ui}", DIL_ADI[Dil.kod()] ?: "English")
        a.forEachIndexed { i, v -> s = s.replace("{$i}", v?.toString() ?: "") }
        return s
    }

    /** uri: Gemini dosya adresi; veri: küçük videolar için doğrudan gönderilen base64 (yükleme/bekleme yok) */
    data class Dosya(val uri: String, val mime: String, val veri: String? = null) { val dogrudan get() = veri != null }
    data class Mesaj(val kullanici: Boolean, val metin: String)

    private suspend fun modeller(anahtar: String): List<String> {
        Ayar.nesne("aiModeller")?.let { o -> if (System.currentTimeMillis() - o.optLong("z") < 86_400_000) o.optJSONArray("l").metinler().let { if (it.isNotEmpty()) return it } }
        val r = Ag.istek("GET", TABAN + "v1beta/models?pageSize=200", mapOf("x-goog-api-key" to anahtar))
        if (r.durum != 200) return emptyList()
        val surum = { n: String -> Regex("gemini-(\\d+(?:\\.\\d+)?)").find(n)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0 }
        val l = try {
            JSONObject(r.metin).optJSONArray("models").nesneler()
                .filter { it.optJSONArray("supportedGenerationMethods").metinler().contains("generateContent") }
                .map { it.optString("name").removePrefix("models/") }
                .filter { it.startsWith("gemini-") && it.contains("flash") && !Regex("lite|image|tts|audio|live|embed|vision|thinking|exp|robotics|computer").containsMatchIn(it) }
                .sortedWith(compareByDescending<String> { surum(it) }.thenBy { if (it.contains("preview")) 1 else 0 }.thenBy { it.length })
        } catch (_: Exception) { emptyList() }
        if (l.isNotEmpty()) Ayar.nesneKoy("aiModeller", JSONObject().put("z", System.currentTimeMillis()).put("l", JSONArray(l)))
        return l
    }

    /** Metin (ya da JSON) yanıt. JSON istenirse JSONObject/JSONArray metni döner. */
    suspend fun sor(istem: String, json: Boolean = false, sistem: String = "", gecmis: List<Mesaj> = emptyList(), sicaklik: Double = 0.8, dosya: Dosya? = null,
                    ara: Boolean = false, resimler: List<Pair<String, String>> = emptyList()): String =
        if (dosya == null && resimler.isEmpty()) sorIc(istem, json, sistem, gecmis, sicaklik, dosya, ara, resimler) else ArkaPlan.ile(YT.bag, YT.bag.getString(com.benim.kanalkocu.R.string.isAnaliz), YT.bag.getString(com.benim.kanalkocu.R.string.isAnalizBitti)) { sorIc(istem, json, sistem, gecmis, sicaklik, dosya, ara, resimler) }

    private suspend fun sorIc(istem: String, json: Boolean, sistem: String, gecmis: List<Mesaj>, sicaklik: Double, dosya: Dosya?,
                    ara: Boolean, resimler: List<Pair<String, String>>): String {
        val anahtar = Ayar.aiAnahtar
        if (anahtar.isBlank()) throw ApiHata("aiYok")
        val icerik = JSONArray()
        gecmis.forEach { icerik.put(JSONObject().put("role", if (it.kullanici) "user" else "model").put("parts", JSONArray().put(JSONObject().put("text", it.metin)))) }
        val parca = JSONArray()
        if (dosya != null) {
            if (dosya.veri != null) parca.put(JSONObject().put("inline_data", JSONObject().put("mime_type", dosya.mime).put("data", dosya.veri)))
            else parca.put(JSONObject().put("file_data", JSONObject().put("mime_type", dosya.mime).put("file_uri", dosya.uri)))
        }
        resimler.forEach { (mime, veri) -> parca.put(JSONObject().put("inline_data", JSONObject().put("mime_type", mime).put("data", veri))) }
        parca.put(JSONObject().put("text", istem))
        icerik.put(JSONObject().put("role", "user").put("parts", parca))
        val ayar = JSONObject().put("temperature", sicaklik).put("maxOutputTokens", 32768)
        if (json && !ara) ayar.put("responseMimeType", "application/json")
        // Video: düşük çözünürlükte izlet (daha az jeton, daha hızlı, büyük videolarda sınır aşılmaz)
        if (dosya != null && dosya.mime.startsWith("video")) ayar.put("mediaResolution", "MEDIA_RESOLUTION_LOW")
        val govde = JSONObject().put("contents", icerik).put("generationConfig", ayar)
        // Güncel bilgi: Google araması ve bağlantı okuma
        if (ara) govde.put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())).put(JSONObject().put("url_context", JSONObject())))
        if (sistem.isNotBlank()) govde.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", sistem))))

        val sira = (modeller(anahtar).take(3) + "gemini-flash-latest").distinct().toMutableList()
        var son: ApiHata? = null
        var mi = 0
        var dusunmeAyari = true
        while (mi < sira.size && mi < 6) {
            val m = sira[mi]
            var deneme = 0
            while (deneme < 3) {
                // Hız: uzun "düşünme" kapalı/az (SEO ve metin işleri için yeterli)
                ayar.remove("thinkingConfig")
                if (dusunmeAyari) when {
                    Regex("gemini-([3-9]|\\d{2})").containsMatchIn(m) -> ayar.put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
                    m.contains("2.5") && m.contains("flash") -> ayar.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
                }
                val r = Ag.istek("POST", TABAN + "v1beta/models/$m:generateContent", mapOf("Content-Type" to "application/json", "x-goog-api-key" to anahtar), govde.toString(), 300_000)
                if (r.durum == 400 && ayar.has("mediaResolution") && Regex("media_?resolution", RegexOption.IGNORE_CASE).containsMatchIn(r.metin)) { ayar.remove("mediaResolution"); continue }
                if (r.durum == 400 && ayar.has("thinkingConfig") && Regex("thinking", RegexOption.IGNORE_CASE).containsMatchIn(r.metin)) { dusunmeAyari = false; continue }
                if (r.durum == 0 && deneme < 1) { deneme++; delay(3000); continue }
                // İnternet yok / alan adı çözülemedi: yapay zekâ hatası değil, bağlantı hatası
                if (r.durum == 0 && Regex("resolve host|No address|Network is unreachable|failed to connect|timed out|Connection reset", RegexOption.IGNORE_CASE).containsMatchIn(r.metin)) throw ApiHata("ag", r.metin)
                if (r.durum == 200) {
                    val j = try { JSONObject(r.metin) } catch (_: Exception) { JSONObject() }
                    val aday = j.optJSONArray("candidates").nesneler().firstOrNull() ?: JSONObject()
                    val metin = aday.optJSONObject("content")?.optJSONArray("parts").nesneler().filter { !it.optBoolean("thought") }.joinToString("") { it.optString("text") }
                    if (metin.isBlank()) { son = ApiHata("aiHata", "boş yanıt (" + aday.optString("finishReason", "?") + ")"); break }
                    Ayar.aiModel = m
                    if (!json) return metin
                    val t = metin.trim()
                    val bas = listOf(t.indexOf('{'), t.indexOf('[')).filter { it >= 0 }.minOrNull() ?: -1
                    val bit = maxOf(t.lastIndexOf('}'), t.lastIndexOf(']'))
                    if (bas >= 0 && bit > bas) return t.substring(bas, bit + 1)
                    son = ApiHata("aiHata", "yanıt yarım kaldı (" + aday.optString("finishReason", "?") + ")"); break
                }
                son = YT.hataCoz(r.durum, r.metin)
                if (r.durum == 429 || r.durum == 503 || r.durum == 500) {
                    val g = Regex("retry in ([\\d.]+)s", RegexOption.IGNORE_CASE).find(r.metin) ?: Regex("\"retryDelay\":\\s*\"(\\d+)s\"").find(r.metin)
                    // Yoğunluk (503/500): kısa bekle, sonra hemen başka modele geç; kota (429): en fazla 20 sn bekle
                    val sn = g?.groupValues?.get(1)?.toDoubleOrNull()?.let { minOf(20, it.toInt() + 1) } ?: if (r.durum == 429) 10 else 2
                    val sinir = if (r.durum == 429) 2 else 1
                    if (deneme < sinir && !Regex("per ?day|PerDay", RegexOption.IGNORE_CASE).containsMatchIn(r.metin)) { delay(sn * 1000L); deneme++; continue }
                    break
                }
                if (r.durum == 404 || (r.durum == 400 && Regex("model|max_?output", RegexOption.IGNORE_CASE).containsMatchIn(r.metin))) {
                    Regex("use (?:models/)?(gemini-[\\w.-]+)", RegexOption.IGNORE_CASE).find(r.metin)?.groupValues?.get(1)?.trimEnd('.')?.let { if (it !in sira) sira.add(mi + 1, it) }
                    Ayar.nesneKoy("aiModeller", null)
                    break
                }
                if (Regex("API key", RegexOption.IGNORE_CASE).containsMatchIn(son.message ?: "")) throw ApiHata("API_KEY_INVALID")
                throw ApiHata("aiHata", son.message ?: "HTTP ${r.durum}")
            }
            mi++
        }
        Ayar.nesneKoy("aiModeller", null)
        if (son?.durum == 429) throw ApiHata("aiKota", son.message)
        throw ApiHata("aiHata", son?.message)
    }

    suspend fun json(istem: String, sicaklik: Double = 0.8, dosya: Dosya? = null, ara: Boolean = false): JSONObject {
        val m = try { sor(istem, json = true, sicaklik = sicaklik, dosya = dosya, ara = ara) }
            catch (e: ApiHata) { if (ara && e.kod == "aiHata" && e.durum == 400) sor(istem, json = true, sicaklik = sicaklik, dosya = dosya) else throw e }
        return if (m.trim().startsWith("[")) JSONObject().put("liste", JSONArray(m)) else JSONObject(m)
    }

    /** JSON yanıttan ilk uygun diziyi alır (fikirler / ideas / liste ...) */
    fun dizi(o: JSONObject, vararg adlar: String): JSONArray = adlar.firstNotNullOfOrNull { o.optJSONArray(it) } ?: o.optJSONArray("liste") ?: JSONArray()

    /** Videoyu Gemini Dosya API'sine yükler, işlenmesini bekler */
    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    suspend fun videoYukle(c: Context, uri0: Uri, mime0: String, ilerleme: (Int) -> Unit, isleniyor: () -> Unit, kucultuluyor: (Int) -> Unit = {}): Dosya =
        ArkaPlan.ile(c.applicationContext, c.getString(com.benim.kanalkocu.R.string.isYukleme)) {
            videoYukleIc(c, uri0, mime0, { ilerleme(it); ArkaPlan.guncelle(c.applicationContext, c.getString(com.benim.kanalkocu.R.string.isYukleme), it) }, {
                isleniyor(); ArkaPlan.guncelle(c.applicationContext, c.getString(com.benim.kanalkocu.R.string.isIsleniyor), -1) }, { kucultuluyor(it); ArkaPlan.guncelle(c.applicationContext, c.getString(com.benim.kanalkocu.R.string.isKucultme), it) })
        }

    @androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
    private suspend fun videoYukleIc(c: Context, uri0: Uri, mime0: String, ilerleme: (Int) -> Unit, isleniyor: () -> Unit, kucultuluyor: (Int) -> Unit): Dosya {
        val anahtar = Ayar.aiAnahtar
        if (anahtar.isBlank()) throw ApiHata("aiYok")
        // Büyük videoyu analiz için küçült (orijinal dosya değişmez)
        var uri = uri0; var mime = mime0
        val kucuk = if (Kucult.boyut(c, uri0).let { it < 0 || it > Kucult.SINIR }) { kucultuluyor(0); try { Kucult.yap(c, uri0, kucultuluyor) } catch (_: Exception) { null } } else null
        if (kucuk != null) { uri = Uri.fromFile(kucuk); mime = "video/mp4" }
        // Hızlı yol: küçük video (kısa Shorts) doğrudan isteğin içinde gider; Dosya API'ye yükleme ve "işleniyor" beklemesi olmaz
        val son = Kucult.boyut(c, uri)
        if (son in 1..Kucult.DOGRUDAN) {
            val b64 = withContext(Dispatchers.IO) { c.contentResolver.openInputStream(uri)!!.use { android.util.Base64.encodeToString(it.readBytes(), android.util.Base64.NO_WRAP) } }
            kucuk?.delete(); ilerleme(100)
            return Dosya("", mime.ifBlank { "video/mp4" }.replace("video/*", "video/mp4"), b64)
        }
        val dosya = withContext(Dispatchers.IO) {
            var gecici: File? = null
            try {
                var boyut = try { c.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1 } catch (_: Exception) { -1L }
                if (boyut <= 0) {
                    gecici = File(c.cacheDir, "yukleme.vid")
                    c.contentResolver.openInputStream(uri)!!.use { i -> gecici.outputStream().use { o -> i.copyTo(o) } }
                    boyut = gecici.length()
                }
                val c1 = URL(TABAN + "upload/v1beta/files").openConnection() as HttpURLConnection
                c1.requestMethod = "POST"; c1.connectTimeout = 30000; c1.readTimeout = 60000; c1.doOutput = true
                mapOf("x-goog-api-key" to anahtar, "X-Goog-Upload-Protocol" to "resumable", "X-Goog-Upload-Command" to "start",
                    "X-Goog-Upload-Header-Content-Length" to boyut.toString(), "X-Goog-Upload-Header-Content-Type" to mime, "Content-Type" to "application/json")
                    .forEach { (a, v) -> c1.setRequestProperty(a, v) }
                if (Ag.imza.isNotEmpty()) { c1.setRequestProperty("X-Android-Package", Ag.paket); c1.setRequestProperty("X-Android-Cert", Ag.imza) }
                c1.outputStream.use { it.write("{\"file\":{\"display_name\":\"kanalkocu\"}}".toByteArray()) }
                val d1 = c1.responseCode; val yer = c1.getHeaderField("x-goog-upload-url")
                if (d1 >= 300 || yer == null) throw YT.hataCoz(d1, Ag.oku(if (d1 >= 400) c1.errorStream else c1.inputStream))
                val c2 = URL(yer).openConnection() as HttpURLConnection
                c2.requestMethod = "POST"; c2.connectTimeout = 30000; c2.readTimeout = 300000; c2.doOutput = true
                c2.setFixedLengthStreamingMode(boyut)
                c2.setRequestProperty("X-Goog-Upload-Offset", "0"); c2.setRequestProperty("X-Goog-Upload-Command", "upload, finalize")
                (if (gecici != null) gecici.inputStream() else c.contentResolver.openInputStream(uri)!!).use { i ->
                    c2.outputStream.use { o ->
                        val t = ByteArray(65536); var giden = 0L; var son = -1
                        while (true) { val n = i.read(t); if (n <= 0) break; o.write(t, 0, n); giden += n
                            val yz = (giden * 100 / boyut).toInt(); if (yz != son) { son = yz; withContext(Dispatchers.Main) { ilerleme(yz) } } }
                    }
                }
                val d2 = c2.responseCode; val m = Ag.oku(if (d2 >= 400) c2.errorStream else c2.inputStream)
                if (d2 != 200) throw YT.hataCoz(d2, m)
                JSONObject(m).optJSONObject("file") ?: JSONObject()
            } finally { gecici?.delete(); kucuk?.delete() }
        }
        var f = dosya
        var i = 0
        while (f.optString("state") == "PROCESSING" && i++ < 200) {
            isleniyor(); delay(3000)
            val g = Ag.istek("GET", TABAN + "v1beta/" + f.optString("name"), mapOf("x-goog-api-key" to anahtar))
            if (g.durum == 200) f = JSONObject(g.metin) else throw YT.hataCoz(g.durum, g.metin)
        }
        if (f.optString("state") != "ACTIVE") throw ApiHata("aiHata", "video işlenemedi: " + f.optString("state") + " " + (f.optJSONObject("error")?.optString("message") ?: ""))
        return Dosya(f.optString("uri"), f.optString("mimeType").ifBlank { mime })
    }

    /* ---------- Görsel üretimi (kapak) ---------- */
    private suspend fun resimModelleri(anahtar: String): List<String> {
        Ayar.nesne("aiResimModel")?.let { o -> if (System.currentTimeMillis() - o.optLong("z") < 86_400_000) o.optJSONArray("l").metinler().let { if (it.isNotEmpty()) return it } }
        val r = Ag.istek("GET", TABAN + "v1beta/models?pageSize=200", mapOf("x-goog-api-key" to anahtar))
        if (r.durum != 200) return emptyList()
        val surum = { n: String -> Regex("gemini-(\\d+(?:\\.\\d+)?)").find(n)?.groupValues?.get(1)?.toDoubleOrNull() ?: 0.0 }
        val l = try {
            JSONObject(r.metin).optJSONArray("models").nesneler()
                .filter { it.optJSONArray("supportedGenerationMethods").metinler().contains("generateContent") }
                .map { it.optString("name").removePrefix("models/") }
                .filter { it.startsWith("gemini-") && it.contains("image") && !it.contains("tts") }
                .sortedWith(compareBy<String> { if (it.contains("flash")) 0 else 1 }.thenByDescending { surum(it) }.thenBy { if (it.contains("preview")) 1 else 0 })
        } catch (_: Exception) { emptyList() }
        if (l.isNotEmpty()) Ayar.nesneKoy("aiResimModel", JSONObject().put("z", System.currentTimeMillis()).put("l", JSONArray(l)))
        return l
    }

    /** İstemden görsel üretir. referans: (mime, base64) isteğe bağlı fotoğraf. oran: "9:16" ya da "16:9". PNG/JPEG baytları döner. */
    suspend fun resimUret(istem: String, referans: Pair<String, String>?, oran: String): ByteArray =
        ArkaPlan.ile(YT.bag, YT.bag.getString(com.benim.kanalkocu.R.string.isKapak), YT.bag.getString(com.benim.kanalkocu.R.string.isKapakBitti)) { resimUretIc(istem, referans, oran) }

    private suspend fun resimUretIc(istem: String, referans: Pair<String, String>?, oran: String): ByteArray {
        val anahtar = Ayar.aiAnahtar
        if (anahtar.isBlank()) throw ApiHata("aiYok")
        val parca = JSONArray()
        referans?.let { parca.put(JSONObject().put("inline_data", JSONObject().put("mime_type", it.first).put("data", it.second))) }
        parca.put(JSONObject().put("text", istem))
        val sira = (resimModelleri(anahtar).take(3) + "gemini-2.5-flash-image").distinct()
        var son: ApiHata? = null
        for (m in sira) {
            for (oranli in listOf(true, false)) {
                val ayar = JSONObject().put("responseModalities", JSONArray().put("TEXT").put("IMAGE"))
                if (oranli) ayar.put("imageConfig", JSONObject().put("aspectRatio", oran))
                val govde = JSONObject().put("contents", JSONArray().put(JSONObject().put("role", "user").put("parts", parca))).put("generationConfig", ayar)
                val r = Ag.istek("POST", TABAN + "v1beta/models/$m:generateContent", mapOf("Content-Type" to "application/json", "x-goog-api-key" to anahtar), govde.toString())
                if (r.durum == 200) {
                    val p = JSONObject(r.metin).optJSONArray("candidates").nesneler().firstOrNull()?.optJSONObject("content")?.optJSONArray("parts").nesneler()
                    val veri = p.firstNotNullOfOrNull { (it.optJSONObject("inlineData") ?: it.optJSONObject("inline_data"))?.optString("data")?.takeIf { d -> d.isNotBlank() } }
                    if (veri != null) return android.util.Base64.decode(veri, android.util.Base64.DEFAULT)
                    son = ApiHata("aiHata", p.joinToString(" ") { it.optString("text") }.take(200).ifBlank { "görsel dönmedi" }); break
                }
                son = YT.hataCoz(r.durum, r.metin)
                if (r.durum == 400 && oranli && Regex("aspect|imageConfig|image_config", RegexOption.IGNORE_CASE).containsMatchIn(r.metin)) continue
                break
            }
            if (son?.durum == 429) break
        }
        Ayar.nesneKoy("aiResimModel", null)
        if (son?.durum == 429) throw ApiHata("aiResimKota", son.message)
        throw ApiHata("aiHata", son?.message)
    }
}
