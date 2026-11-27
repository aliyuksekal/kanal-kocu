package com.benim.kanalkocu.veri

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/** Puanlama ve hesaplar: aykırı video, kelime puanı, SEO puanı, en iyi saat, kanal denetimi. */
object Puan {
    fun sinir(x: Double, a: Double = 0.0, b: Double = 100.0) = max(a, min(b, x))
    fun medyan(d: List<Double>): Double {
        val a = d.filter { it.isFinite() }.sorted(); if (a.isEmpty()) return 0.0
        val m = a.size / 2; return if (a.size % 2 == 1) a[m] else (a[m - 1] + a[m]) / 2
    }
    private fun lg(x: Double) = log10(max(1.0, x))

    /** Kanalın kendi ortalamasına göre kaç kat (Shorts ve uzunlar ayrı) */
    fun aykiriIsaretle(v: List<Video>): List<Video> {
        for (tur in listOf(true, false)) {
            val grup = v.filter { it.kisa == tur && !it.canli }
            val olgun = grup.filter { it.saat > 72 }
            val ref = max(1.0, medyan((if (olgun.size >= 3) olgun else grup).map { it.izl.toDouble() }))
            grup.forEach { x ->
                val beklenen = if (x.saat < 72) ref * min(1.0, 0.35 + 0.65 * (x.saat / 72)) else ref
                x.kat = x.izl / max(1.0, beklenen)
            }
        }
        return v
    }

    data class KelimePuani(val talep: Int, val rekabet: Int, val genel: Int, val tahmin: Long, val izlMed: Double, val vpdMed: Double,
                           val aboneMed: Double, val yeniGuclu: Int, val kucukKanalBasari: Int, val tamEslesme: Double)

    fun kelimePuani(kelime: String, arama: YT.Arama, genis: YT.Genis?): KelimePuani {
        val k = kelime.lowercase().trim(); val parca = k.split(Regex("\\s+")).filter { it.length > 2 }
        val ilk = arama.videolar.take(20)
        val izlMed = medyan(ilk.map { it.izl.toDouble() })
        val vpdMed = medyan(ilk.map { it.izl / max(1.0, it.saat / 24) })
        val yeniGuclu = ilk.count { it.saat < 24 * 60 && it.izl > max(1000.0, izlMed * 0.5) }
        val aboneMed = medyan(ilk.map { (it.kanalAbone ?: 0).toDouble() })
        val kucuk = ilk.count { (it.kanalAbone ?: 0) < 10000 && it.izl > 50000 }
        val n = max(1, ilk.size).toDouble()
        val tam = ilk.count { it.baslik.lowercase().contains(k) } / n
        val parcaE = ilk.count { x -> parca.isNotEmpty() && parca.all { x.baslik.lowercase().contains(it) } } / n
        val izlGuc = sinir((lg(izlMed) - 2) / 4.5 * 100); val gunlukGuc = sinir((lg(vpdMed) - 1) / 4 * 100)
        val oneriGuc = if (genis != null) sinir(genis.dogrudan.size / 10.0 * 60 + (if (genis.kendiSirasi == 0) 40 else if (genis.kendiSirasi > 0) 25 else 0)) else 40.0
        val ilgiliGuc = if (genis != null) sinir(genis.ilgili.size / 60.0 * 100) else 50.0
        val talep = sinir(izlGuc * 0.35 + gunlukGuc * 0.3 + oneriGuc * 0.2 + ilgiliGuc * 0.15)
        val aboneGuc = sinir((lg(aboneMed) - 3) / 4 * 100); val sonucGuc = sinir((lg(arama.toplam.toDouble()) - 3) / 3.5 * 100)
        var rekabet = sinir(aboneGuc * 0.4 + (tam * 0.7 + parcaE * 0.3) * 100 * 0.3 + sonucGuc * 0.2 + sinir(yeniGuclu / 8.0 * 100) * 0.1)
        rekabet = sinir(rekabet - kucuk * 4)
        val genel = sinir(talep * 0.55 + (100 - rekabet) * 0.45).roundToInt()
        val tahmin = ((10.0.pow(1.6 + talep / 100 * 4.2) / 10).roundToInt() * 10).toLong()
        return KelimePuani(talep.roundToInt(), rekabet.roundToInt(), genel, tahmin, izlMed, vpdMed, aboneMed, yeniGuclu, kucuk, tam)
    }

    fun sansim(benimAbone: Long?, kp: KelimePuani): Int? {
        if (benimAbone == null) return null
        val oran = (benimAbone + 50.0) / max(100.0, kp.aboneMed)
        return sinir(40 + lg(oran * 10) * 25 - kp.rekabet * 0.3 + kp.kucukKanalBasari * 6).roundToInt()
    }

    /* ---------- SEO ---------- */
    data class Madde(val ok: Boolean, val metin: String, val ipucu: String, val agirlik: Int = 1)
    data class Seo(val puan: Int, val maddeler: List<Madde>, val baslikUzunluk: Int, val etiketUzunluk: Int)

    private val GUCLU = listOf("what if", "why", "how", "secret", "never", "shocking", "insane", "real", "actually", "truth", "biggest", "smallest", "fastest",
        "impossible", "vs", "only", "every", "nobody", "finally", "explained", "hidden", "strange", "scary", "mind", "times", "compared", "size", "scale",
        "neden", "nasıl", "gerçek", "sır", "asla", "inanılmaz", "en büyük", "imkansız", "kimse", "şok")

    /** m: metin anahtarını gerçek metne çeviren işlev (R.string) */
    fun seo(kelime: String, baslik: String, aciklama: String, etiketler: List<String>, kisa: Boolean, m: (String) -> String): Seo {
        val l = ArrayList<Madde>(); val k = kelime.lowercase().trim(); val B = baslik.lowercase(); val A = aciklama.lowercase()
        fun e(ok: Boolean, a: String, w: Int, ip: String) = l.add(Madde(ok, m(a), m(ip), w))
        val var_ = k.isNotEmpty() && (B.contains(k) || k.split(Regex("\\s+")).filter { it.length > 2 }.let { p -> p.isNotEmpty() && p.all { B.contains(it) } })
        e(k.isNotEmpty(), "seo_kelimeSec", 6, "seo_kelimeSecI")
        e(var_, "seo_baslikKelime", 16, "seo_baslikKelimeI")
        e(var_ && B.indexOf(k.split(" ").first()).let { it in 0..29 }, "seo_baslikBas", 6, "seo_baslikBasI")
        val bu = baslik.codePointCount(0, baslik.length)
        e(bu in 20..(if (kisa) 60 else 70), "seo_baslikUzunluk", 10, if (kisa) "seo_baslikUzunlukKI" else "seo_baslikUzunlukI")
        e(GUCLU.any { B.contains(it) } || baslik.any { it.isDigit() } || baslik.contains('?') || baslik.contains('!'), "seo_baslikMerak", 8, "seo_baslikMerakI")
        e(baslik.isNotEmpty() && baslik != baslik.uppercase(), "seo_buyukHarf", 4, "seo_buyukHarfI")
        e(k.isNotEmpty() && A.take(160).contains(k), "seo_aciklamaBas", 12, "seo_aciklamaBasI")
        val kel = aciklama.split(Regex("\\s+")).count { it.isNotBlank() }
        e(if (kisa) kel >= 25 else kel >= 150, "seo_aciklamaUzun", 8, if (kisa) "seo_aciklamaUzunKI" else "seo_aciklamaUzunI")
        val hash = Regex("#[\\p{L}\\d_]+").findAll(aciklama + " " + baslik).count()
        e(hash in 1..5, "seo_hashtag", 6, "seo_hashtagI")
        if (kisa) e(Regex("#shorts", RegexOption.IGNORE_CASE).containsMatchIn(aciklama + baslik), "seo_shortsEtiket", 3, "seo_shortsEtiketI")
        else e(Regex("\\d{1,2}:\\d{2}").containsMatchIn(aciklama), "seo_zamanDamga", 4, "seo_zamanDamgaI")
        e(Regex("subscribe|abone|follow|takip|comment|yorum|like|beğen", RegexOption.IGNORE_CASE).containsMatchIn(aciklama), "seo_cta", 4, "seo_ctaI")
        val et = etiketler.map { it.trim() }.filter { it.isNotEmpty() }; val etUz = et.joinToString(",").length
        e(et.size >= 5, "seo_etiketSayi", 6, "seo_etiketSayiI")
        e(etUz <= 500, "seo_etiketSinir", 4, "seo_etiketSinirI")
        e(k.isNotEmpty() && et.any { it.lowercase() == k }, "seo_etiketKelime", 8, "seo_etiketKelimeI")
        val top = l.sumOf { it.agirlik }; val al = l.filter { it.ok }.sumOf { it.agirlik }
        return Seo((al * 100.0 / top).roundToInt(), l, bu, etUz)
    }

    /** Öneriler + en iyi videoların etiketleri → etiket listesi */
    fun etiketTopla(kelime: String, videolar: List<Video>, ilgili: List<Pair<String, Int>>): List<String> {
        val say = LinkedHashMap<String, Double>()
        fun ekle(e: String, p: Double) { val x = e.lowercase().trim().replace(Regex("\\s+"), " "); if (x.length in 2..60) say[x] = (say[x] ?: 0.0) + p }
        if (kelime.isNotBlank()) ekle(kelime, 100.0)
        videolar.take(15).forEachIndexed { i, v -> v.etiketler.forEach { ekle(it, 3 + (15 - i) / 5.0) } }
        ilgili.take(25).forEachIndexed { i, x -> ekle(x.first, 4 + (25 - i) / 8.0) }
        return say.entries.sortedByDescending { it.value }.map { it.key }
    }

    fun etiketSigdir(l: List<String>, sinir: Int = 480): List<String> {
        val out = ArrayList<String>(); var uz = 0
        for (e in l) { val x = e.length + if (out.isEmpty()) 0 else 1; if (uz + x > sinir) continue; out.add(e); uz += x }
        return out
    }

    /* ---------- En iyi paylaşım saati ---------- */
    private val ULKE = mapOf(
        "US" to listOf("America/New_York" to .47, "America/Chicago" to .29, "America/Denver" to .07, "America/Los_Angeles" to .17),
        "CA" to listOf("America/Toronto" to .6, "America/Vancouver" to .25, "America/Edmonton" to .15),
        "GB" to listOf("Europe/London" to 1.0), "IE" to listOf("Europe/Dublin" to 1.0), "DE" to listOf("Europe/Berlin" to 1.0), "FR" to listOf("Europe/Paris" to 1.0),
        "ES" to listOf("Europe/Madrid" to 1.0), "IT" to listOf("Europe/Rome" to 1.0), "NL" to listOf("Europe/Amsterdam" to 1.0), "BE" to listOf("Europe/Brussels" to 1.0),
        "PL" to listOf("Europe/Warsaw" to 1.0), "SE" to listOf("Europe/Stockholm" to 1.0), "NO" to listOf("Europe/Oslo" to 1.0), "DK" to listOf("Europe/Copenhagen" to 1.0),
        "FI" to listOf("Europe/Helsinki" to 1.0), "AT" to listOf("Europe/Vienna" to 1.0), "CH" to listOf("Europe/Zurich" to 1.0), "PT" to listOf("Europe/Lisbon" to 1.0),
        "GR" to listOf("Europe/Athens" to 1.0), "RO" to listOf("Europe/Bucharest" to 1.0), "CZ" to listOf("Europe/Prague" to 1.0), "HU" to listOf("Europe/Budapest" to 1.0),
        "UA" to listOf("Europe/Kyiv" to 1.0), "RU" to listOf("Europe/Moscow" to .8, "Asia/Yekaterinburg" to .2), "TR" to listOf("Europe/Istanbul" to 1.0),
        "AU" to listOf("Australia/Sydney" to .7, "Australia/Perth" to .3), "NZ" to listOf("Pacific/Auckland" to 1.0), "IN" to listOf("Asia/Kolkata" to 1.0),
        "PK" to listOf("Asia/Karachi" to 1.0), "BD" to listOf("Asia/Dhaka" to 1.0), "PH" to listOf("Asia/Manila" to 1.0), "ID" to listOf("Asia/Jakarta" to 1.0),
        "MY" to listOf("Asia/Kuala_Lumpur" to 1.0), "SG" to listOf("Asia/Singapore" to 1.0), "JP" to listOf("Asia/Tokyo" to 1.0), "KR" to listOf("Asia/Seoul" to 1.0),
        "VN" to listOf("Asia/Ho_Chi_Minh" to 1.0), "TH" to listOf("Asia/Bangkok" to 1.0), "BR" to listOf("America/Sao_Paulo" to 1.0), "MX" to listOf("America/Mexico_City" to 1.0),
        "AR" to listOf("America/Argentina/Buenos_Aires" to 1.0), "CO" to listOf("America/Bogota" to 1.0), "CL" to listOf("America/Santiago" to 1.0), "PE" to listOf("America/Lima" to 1.0),
        "ZA" to listOf("Africa/Johannesburg" to 1.0), "NG" to listOf("Africa/Lagos" to 1.0), "EG" to listOf("Africa/Cairo" to 1.0), "KE" to listOf("Africa/Nairobi" to 1.0),
        "SA" to listOf("Asia/Riyadh" to 1.0), "AE" to listOf("Asia/Dubai" to 1.0), "IL" to listOf("Asia/Jerusalem" to 1.0), "AZ" to listOf("Asia/Baku" to 1.0),
        "UZ" to listOf("Asia/Tashkent" to 1.0), "KZ" to listOf("Asia/Almaty" to 1.0)
    )
    private val EGRI = doubleArrayOf(3.0, 2.0, 1.5, 1.0, .8, .8, 1.2, 2.0, 2.6, 3.0, 3.5, 4.0, 5.0, 5.2, 5.3, 5.8, 6.4, 7.0, 8.0, 9.0, 9.6, 9.2, 7.4, 5.0)
    fun yerelSaat(tz: String, utcSaat: Int): Int {
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC")); c.set(Calendar.HOUR_OF_DAY, utcSaat); c.set(Calendar.MINUTE, 0)
        val y = Calendar.getInstance(TimeZone.getTimeZone(tz)); y.timeInMillis = c.timeInMillis
        return y.get(Calendar.HOUR_OF_DAY)
    }
    data class Saat(val saatler: DoubleArray, val oneri: Int, val zirve: Int)
    fun enIyiSaat(ulkeler: List<Pair<String, Double>>, benimTz: String = "Europe/Istanbul"): Saat? {
        val yog = DoubleArray(24); var top = 0.0
        ulkeler.forEach { (u, pay) -> val dl = ULKE[u] ?: return@forEach; if (pay <= 0) return@forEach; top += pay
            dl.forEach { (tz, w) -> for (h in 0..23) yog[h] += pay * w * EGRI[yerelSaat(tz, h)] } }
        if (top == 0.0) return null
        val benim = DoubleArray(24); for (h in 0..23) benim[yerelSaat(benimTz, h)] = yog[h] / top
        var en = 0; var enP = -1.0
        for (h in 0..23) { val p = benim[(h + 1) % 24] + benim[(h + 2) % 24] * 1.2 + benim[(h + 3) % 24]; if (p > enP) { enP = p; en = h } }
        return Saat(benim, en, benim.indices.maxBy { benim[it] })
    }

    /* ---------- Kanal denetimi ---------- */
    fun denetim(k: Kanal, v: List<Video>, m: (String) -> String, karakter: String, gun: String): Pair<Int, List<Madde>> {
        val l = ArrayList<Madde>()
        fun e(ok: Boolean, a: String, ip: String, d: String? = null) = l.add(Madde(ok, m(a) + (if (d != null) " — $d" else ""), m(ip)))
        val n = max(1, v.size).toDouble()
        val son30 = v.count { it.saat < 24 * 30 }; val kisaOran = v.count { it.kisa } / n
        e(k.aciklama.length >= 200, "d_aciklama", "d_aciklamaI", "${k.aciklama.length} $karakter")
        e(k.anahtarKelimeler.length > 10, "d_anahtar", "d_anahtarI")
        e(k.ulke.isNotBlank(), "d_ulke", "d_ulkeI", k.ulke.ifBlank { "-" })
        e(k.banner, "d_banner", "d_bannerI")
        e(k.ozelAd.isNotBlank(), "d_ozelAd", "d_ozelAdI", k.ozelAd.ifBlank { "-" })
        e(son30 >= (if (kisaOran > .5) 12 else 4), "d_siklik", "d_siklikI", "$son30 / 30 $gun")
        val et = v.count { it.etiketler.size >= 5 } / n; e(et >= .8, "d_etiketler", "d_etiketlerI", "${(et * 100).roundToInt()}%")
        val ac = v.count { it.aciklama.split(Regex("\\s+")).size >= 20 } / n; e(ac >= .8, "d_aciklamalar", "d_aciklamalarI", "${(ac * 100).roundToInt()}%")
        val ob = if (v.isEmpty()) 0 else v.sumOf { it.baslik.length } / v.size; e(ob in 25..70, "d_baslik", "d_baslikI", "$ob $karakter")
        val hs = v.count { Regex("#\\w").containsMatchIn(it.aciklama + it.baslik) } / n; e(hs >= .7, "d_hashtag", "d_hashtagI", "${(hs * 100).roundToInt()}%")
        val etk = medyan(v.map { it.etkilesim }); e(etk >= .03, "d_etkilesim", "d_etkilesimI", "%.1f%%".format(etk * 100))
        val dl = v.count { it.dil.isNotBlank() } / n; e(dl >= .8 || k.varsayilanDil.isNotBlank(), "d_dil", "d_dilI")
        val pt = v.count { it.kat >= 2 }; e(pt >= 1, "d_patlayan", "d_patlayanI", pt.toString())
        return (l.count { it.ok } * 100.0 / l.size).roundToInt() to l
    }

    data class Hedef(val hiz: Double, val gun: Int)
    fun hedefTahmini(an: List<YT.Anlik>, hedef: Int): Hedef? {
        if (an.size < 3) return null
        val son = an.takeLast(30)
        val f = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val g = ((f.parse(son.last().g)?.time ?: 0) - (f.parse(son.first().g)?.time ?: 0)) / 864e5
        if (g < 2) return null
        val hiz = (son.last().a - son.first().a) / g
        val kalan = hedef - son.last().a
        if (kalan <= 0) return Hedef(hiz, 0)
        if (hiz <= 0) return Hedef(hiz, Int.MAX_VALUE)
        return Hedef(hiz, ceil(kalan / hiz).toInt())
    }
}
