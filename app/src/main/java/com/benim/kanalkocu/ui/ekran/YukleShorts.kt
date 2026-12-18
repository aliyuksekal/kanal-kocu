package com.benim.kanalkocu.ui.ekran

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.annotation.OptIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.util.UnstableApi
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.ApiHata
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Gemini
import com.benim.kanalkocu.veri.Istem2
import com.benim.kanalkocu.veri.Kapak
import com.benim.kanalkocu.veri.SablonKapak
import com.benim.kanalkocu.veri.ShortsKes
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.Yukleme
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.metinler
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.math.roundToLong

/* ---------- Uzun videodan YouTube Shorts (en fazla 30 sn) ---------- */

private const val ANAHTAR = "shortsIsi"
private fun sAl(): JSONObject? = Ayar.nesne(ANAHTAR)
private fun sKoy(o: JSONObject?) = Ayar.nesneKoy(ANAHTAR, o)
private fun sGuncelle(vararg ciftler: Pair<String, Any?>) {
    val o = JSONObject((sAl() ?: JSONObject()).toString()); ciftler.forEach { (k, v) -> o.put(k, v ?: JSONObject.NULL) }; sKoy(o)
}

private const val EN_IYI_AN = "Watch this whole video. Pick the single most engaging CONTINUOUS segment of at most 30 seconds (prefer 15-30 s) to post as a YouTube Short. " +
    "It must hook the viewer in the first second and make sense on its own, without the rest of the video. The video is {0} seconds long.\n" +
    "Also write for this Short, in {1}: a title (max 60 characters, keyword early, honest, curiosity gap, no ALL CAPS) and a description " +
    "(1-2 short lines, then 3 hashtags including #shorts).\n" +
    "Return JSON: {\"baslangic\": start time in seconds (number), \"sure\": length in seconds (number, 10 to 30), \"neden\": \"one sentence in {ui}: why this moment works\", " +
    "\"baslik\": \"title\", \"aciklama\": \"description\"}"

private fun shortsAciklama(ana: JSONObject, videoId: String): String {
    val ilkSatir = ana.optString("aciklama").lineSequence().firstOrNull { it.isNotBlank() }?.take(180) ?: ""
    return (ilkSatir + "\n\n▶ " + "https://youtu.be/" + videoId + "\n\n#shorts").trim()
}

private fun youtubeyeGonderUri(c: Context, u: Uri, baslik: String): Boolean {
    val i = Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_TITLE, baslik).putExtra(Intent.EXTRA_SUBJECT, baslik)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    i.clipData = ClipData.newRawUri("", u)
    return try { c.startActivity(Intent(i).setPackage("com.google.android.youtube")); true }
    catch (_: Exception) { try { c.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)); true } catch (_: Exception) { false } }
}

/** Bitti ekranındaki "YouTube Shorts" kartı */
@Composable
fun ShortsKarti(is_: JSONObject) {
    val videoId = is_.optString("videoId")
    val v = is_.optJSONObject("video") ?: JSONObject()
    if (v.optString("uri").isBlank() || videoId.isBlank()) return
    Ayar.surum
    val c = LocalContext.current
    val s = sAl()?.takeIf { it.optString("kaynak") == videoId }
    when (s?.optString("asama")) {
        null -> Kart {
            KartBaslik("YouTube Shorts", Icons.Rounded.ContentCut)
            Soluk(stringResource(R.string.sh_tanitim))
            Spacer(Modifier.size(10.dp))
            AnaButon(stringResource(R.string.sh_hazirla), Modifier.fillMaxWidth(), Icons.Rounded.ContentCut) { yeniShorts(c, is_) }
        }
        "bekle" -> ShortsBekle(s)
        "bitti" -> ShortsBitti(s, is_)
        else -> ShortsDuzenle(s, is_)
    }
}

private fun yeniShorts(c: Context, is_: JSONObject) {
    val v = is_.optJSONObject("video") ?: JSONObject(); val u = Uri.parse(v.optString("uri"))
    val p = is_.optJSONObject("paket") ?: JSONObject()
    val toplam = Kapak.videoSuresi(c, u).coerceAtLeast(1_000L)
    val sure = minOf(30_000L, toplam)
    // Gemini'nin önerdiği kapak anının 2 sn öncesinden başla
    val oneri = Kapak.sureOku(p.optString("kapakAni"))
    val bas = ((oneri ?: 0L) - 2_000L).coerceIn(0L, (toplam - sure).coerceAtLeast(0L))
    val dikey = dikeyMi(c, u)
    sKoy(JSONObject().put("kaynak", is_.optString("videoId")).put("asama", "duzen").put("bas", bas).put("sure", sure).put("toplam", toplam)
        .put("kirp", !dikey).put("kapakIlk", true).put("dil", p.optString("dil", "en"))
        .put("baslik", p.optString("baslik").take(100)).put("aciklama", shortsAciklama(p, is_.optString("videoId"))))
}

@OptIn(UnstableApi::class)
@Composable
private fun ShortsDuzenle(s: JSONObject, is_: JSONObject) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    val v = is_.optJSONObject("video") ?: JSONObject(); val u = Uri.parse(v.optString("uri"))
    val p = is_.optJSONObject("paket") ?: JSONObject()
    val toplam = s.optLong("toplam", 30_000L).coerceAtLeast(1_000L)
    var bas by remember { mutableLongStateOf(s.optLong("bas")) }
    var sure by remember { mutableLongStateOf(s.optLong("sure", 30_000L)) }
    var kirp by remember { mutableStateOf(s.optBoolean("kirp", true)) }
    var kapakIlk by remember { mutableStateOf(s.optBoolean("kapakIlk", true)) }
    var baslik by remember { mutableStateOf(s.optString("baslik")) }
    var aciklama by remember { mutableStateOf(s.optString("aciklama")) }
    var neden by remember { mutableStateOf(s.optString("neden")) }
    var onizleme by remember { mutableStateOf<Bitmap?>(null) }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    var ilerleme by remember { mutableIntStateOf(-1) }
    val (mesgul, calistir) = rememberIs()
    val enUzun = minOf(ShortsKes.EN_UZUN_MS, toplam)
    fun kaydet() = sGuncelle("bas" to bas, "sure" to sure, "kirp" to kirp, "kapakIlk" to kapakIlk, "baslik" to baslik, "aciklama" to aciklama, "neden" to neden)
    LaunchedEffect(bas) { delay(250); onizleme = Kapak.kareAl(c, u, bas + 300) }

    Kart {
        KartBaslik("YouTube Shorts", Icons.Rounded.ContentCut)
        // Gemini en iyi anı seçsin
        IkinciButon(stringResource(R.string.sh_geminiSecsin), Modifier.fillMaxWidth(), Icons.Rounded.AutoAwesome, mesgul = mesgul) {
            if (Ayar.aiAnahtar.isBlank()) { bildir(c.getString(R.string.aiGerekli)); return@IkinciButon }
            hata = null
            calistir {
                try {
                    val dosya = is_.optJSONObject("dosya")?.takeIf { System.currentTimeMillis() - it.optLong("z") < 40 * 3_600_000L && it.optString("uri").isNotBlank() }
                        ?.let { Gemini.Dosya(it.optString("uri"), it.optString("mime")) }
                        ?: Gemini.videoYukle(c, u, v.optString("mime", "video/mp4"), { ilerleme = it }, { ilerleme = -1 })
                    ilerleme = -1
                    val dilKod = s.optString("dil", "en")
                    val dilAdi = META_DILLERI.firstOrNull { it.first == dilKod }?.third ?: dilKod
                    val r = Gemini.json(Gemini.istem(EN_IYI_AN, toplam / 1000, "$dilAdi ($dilKod)"), .5, dosya)
                    val b = (r.optDouble("baslangic", 0.0) * 1000).roundToLong().coerceIn(0L, (toplam - 1_000L).coerceAtLeast(0L))
                    val su = (r.optDouble("sure", 30.0) * 1000).roundToLong().coerceIn(5_000L, enUzun)
                    bas = minOf(b, (toplam - su).coerceAtLeast(0L)); sure = su
                    r.optString("baslik").takeIf { it.isNotBlank() }?.let { baslik = it.take(100) }
                    r.optString("aciklama").takeIf { it.isNotBlank() }?.let { aciklama = it + "\n\n▶ https://youtu.be/" + s.optString("kaynak") }
                    neden = r.optString("neden")
                    kaydet()
                } catch (e: Exception) { hata = e }
            }
        }
        if (ilerleme >= 0) Soluk(stringResource(R.string.y_yukleniyor, ilerleme.toString()), Modifier.padding(top = 4.dp))
        if (neden.isNotBlank()) Soluk("✨ $neden", Modifier.padding(top = 6.dp))

        // Önizleme: Shorts görünümü (9:16)
        Box(Modifier.padding(vertical = 10.dp).fillMaxWidth(.5f).align(Alignment.CenterHorizontally).aspectRatio(9f / 16f)
            .clip(RoundedCornerShape(14.dp)).background(androidx.compose.ui.graphics.Color.Black), contentAlignment = Alignment.Center) {
            onizleme?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().aspectRatio(9f / 16f), contentScale = if (kirp) ContentScale.Crop else ContentScale.Fit) }
                ?: CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 3.dp)
        }
        Text(Kapak.sureYaz(bas) + "  →  " + Kapak.sureYaz(bas + sure) + "   (" + (sure / 1000) + " sn)",
            Modifier.fillMaxWidth(), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

        // Başlangıç
        Etiket(stringResource(R.string.sh_baslangic))
        val sonBas = (toplam - sure).coerceAtLeast(0L)
        if (sonBas > 0) Slider(bas.toFloat(), { bas = it.toLong().coerceIn(0L, sonBas) }, valueRange = 0f..sonBas.toFloat(), onValueChangeFinished = { kaydet() })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            IkinciButon("-5s", kucuk = true) { bas = (bas - 5_000).coerceAtLeast(0); kaydet() }
            IkinciButon("-1s", kucuk = true) { bas = (bas - 1_000).coerceAtLeast(0); kaydet() }
            IkinciButon("+1s", kucuk = true) { bas = (bas + 1_000).coerceAtMost(sonBas); kaydet() }
            IkinciButon("+5s", kucuk = true) { bas = (bas + 5_000).coerceAtMost(sonBas); kaydet() }
        }

        // Uzunluk (en fazla 30 sn)
        Etiket(stringResource(R.string.sh_uzunluk))
        val uzunluklar = listOf(10_000L, 15_000L, 20_000L, 30_000L).filter { it <= enUzun }.ifEmpty { listOf(enUzun) }
        CipSatiri(uzunluklar, uzunluklar.firstOrNull { it == sure }, { "${it / 1000} sn" }) { sure = it; bas = bas.coerceAtMost((toplam - it).coerceAtLeast(0L)); kaydet() }

        // Yatay videoyu dikeye çevirme
        Etiket(stringResource(R.string.sh_bicim))
        val bicimler = listOf(true to stringResource(R.string.sh_kirp), false to stringResource(R.string.sh_sigdir))
        CipSatiri(bicimler, bicimler.first { it.first == kirp }, { it.second }) { kirp = it.first; kaydet() }
        Soluk(stringResource(if (kirp) R.string.sh_kirpA else R.string.sh_sigdirA))

        // Başlık / açıklama
        Etiket(stringResource(R.string.baslik))
        Girdi(baslik, { baslik = it; kaydet() })
        Soluk("${baslik.length}/100")
        Etiket(stringResource(R.string.aciklama))
        Girdi(aciklama, { aciklama = it; kaydet() }, satir = 4)
    }

    ShortsKapak(s, u, p, bas, sure, baslik)

    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.sh_kapakIlk), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Soluk(stringResource(R.string.sh_kapakIlkA))
            }
            Switch(kapakIlk, { kapakIlk = it; kaydet() })
        }
        Spacer(Modifier.size(10.dp))
        if (mesgul && ilerleme >= 0) {
            Soluk(stringResource(R.string.sh_hazirlaniyor, ilerleme.toString()))
            Cubuk(ilerleme / 100.0)
            Spacer(Modifier.size(8.dp))
        }
        AnaButon(stringResource(R.string.sh_gonder), Modifier.fillMaxWidth(), Icons.Rounded.Upload, mesgul = mesgul) {
            if (!Ayar.googleBagli) { bildir(c.getString(R.string.sh_googleGerekli)); return@AnaButon }
            kaydet(); hata = null
            calistir {
                try {
                    val kapakDosya = if (kapakIlk) sAl()?.optJSONObject("kapak")?.optString("dosya")?.takeIf { it.isNotBlank() }?.let { java.io.File(it) } else null
                    ilerleme = 0
                    val sonuc = ShortsKes.yap(c, u, bas, sure, kirp, kapakDosya) { ilerleme = it }
                    ilerleme = -1
                    kopyala(c, baslik); bildir(c.getString(R.string.y_baslikKopyalandi))
                    sGuncelle("asama" to "bekle", "klip" to sonuc.uri.toString(), "kapakEklendi" to sonuc.kapakEklendi, "baslangic" to System.currentTimeMillis())
                    if (!youtubeyeGonderUri(c, sonuc.uri, baslik)) bildir(c.getString(R.string.y_youtubeAcilmadi))
                } catch (e: Exception) { ilerleme = -1; hata = e }
            }
        }
        Soluk(stringResource(R.string.sh_galeriNot), Modifier.padding(top = 6.dp))
        hata?.let { HataKutusu(it) }
        IkinciButon(stringResource(R.string.y_vazgec), Modifier.padding(top = 6.dp), kucuk = true) { sKoy(null) }
    }
}

/** Short'un kapağı: klipten kare ya da yapay zekâ / şablon kapak (9:16) */
@Composable
private fun ShortsKapak(s: JSONObject, u: Uri, p: JSONObject, bas: Long, sure: Long, baslik: String) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    val k0 = s.optJSONObject("kapak")
    var tur by remember { mutableStateOf(k0?.optString("tur") ?: "kare") }
    var kareMs by remember { mutableLongStateOf(k0?.optLong("ms", -1)?.takeIf { it >= 0 } ?: (bas + 1_000)) }
    var kare by remember { mutableStateOf<Bitmap?>(null) }
    var ai by remember { mutableStateOf<Bitmap?>(k0?.takeIf { it.optString("tur") == "ai" }?.let { BitmapFactory.decodeFile(it.optString("dosya")) }) }
    var yazi by remember { mutableStateOf("") }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    val (mesgul, calistir) = rememberIs()
    fun kaydet(b: Bitmap, t: String) {
        val f = Kapak.dosyaya(c, "short_kapak_$t.jpg", Kapak.jpeg(dikeyKirp(b)))
        sGuncelle("kapak" to JSONObject().put("tur", t).put("ms", kareMs).put("dosya", f.path))
    }
    // Kapak karesi klibin içinde kalsın
    LaunchedEffect(bas, sure) { if (kareMs !in bas..(bas + sure)) kareMs = bas + minOf(1_000L, sure / 2) }
    LaunchedEffect(kareMs) { kare = Kapak.kareAl(c, u, kareMs); kare?.let { if (tur == "kare") kaydet(it, "kare") } }
    Kart {
        KartBaslik(stringResource(R.string.kapak), androidx.compose.material.icons.Icons.Rounded.Brush)
        val sekmeler = listOf("kare" to stringResource(R.string.videodanKare), "ai" to stringResource(R.string.aiKapak), "yok" to stringResource(R.string.kapakYok))
        Sekmeler(sekmeler.map { it.second }, sekmeler.indexOfFirst { it.first == tur }.coerceAtLeast(0)) { i ->
            tur = sekmeler[i].first
            when (tur) {
                "kare" -> kare?.let { kaydet(it, "kare") }
                "ai" -> ai?.let { kaydet(it, "ai") }
                else -> sGuncelle("kapak" to null)
            }
        }
        val gorsel = if (tur == "ai") ai else if (tur == "kare") kare else null
        gorsel?.let { b ->
            Image(b.asImageBitmap(), null, Modifier.padding(vertical = 8.dp).fillMaxWidth(.45f).align(Alignment.CenterHorizontally)
                .aspectRatio(9f / 16f).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Crop)
        }
        when (tur) {
            "kare" -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                IkinciButon("-1s", kucuk = true) { kareMs = (kareMs - 1000).coerceAtLeast(bas) }
                IkinciButon("-0.2", kucuk = true) { kareMs = (kareMs - 200).coerceAtLeast(bas) }
                Text(Kapak.sureYaz(kareMs), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
                IkinciButon("+0.2", kucuk = true) { kareMs = (kareMs + 200).coerceAtMost(bas + sure - 100) }
                IkinciButon("+1s", kucuk = true) { kareMs = (kareMs + 1000).coerceAtMost(bas + sure - 100) }
            }
            "ai" -> {
                Etiket(stringResource(R.string.kapakYazi)); Girdi(yazi, { yazi = it }, ipucu = stringResource(R.string.kapakYazisiIpucu))
                Spacer(Modifier.size(8.dp))
                AnaButon(stringResource(if (ai == null) R.string.kapakUret else R.string.yenidenUret), Modifier.fillMaxWidth(), Icons.Rounded.Brush, mesgul = mesgul) {
                    hata = null
                    calistir { try {
                        val ref = kare?.let { Kapak.referans(it) }
                        val bmp = try {
                            val veri = Gemini.resimUret(Istem2.kapak("yt", baslik + ". " + p.optString("ozet"), yazi, "vivid, high-energy YouTube Shorts cover, bold readable text", true, ref != null), ref, "9:16")
                            BitmapFactory.decodeByteArray(veri, 0, veri.size)
                        } catch (e: ApiHata) {
                            if (e.kod == "aiYok") throw e
                            bildir(c.getString(R.string.sablonKapakBilgi))
                            if (yazi.isBlank()) yazi = baslik.split(Regex("\\s+")).take(4).joinToString(" ")
                            SablonKapak.ciz(kare?.let { dikeyKirp(it) }, yazi, true)
                        }
                        bmp?.let { ai = it; kaydet(it, "ai") }
                    } catch (e: Exception) { hata = e } }
                }
            }
            else -> Soluk(stringResource(R.string.kapakYokA))
        }
        hata?.let { HataKutusu(it) }
    }
}

/** Video dikey mi (dönüş bilgisi dahil) */
private fun dikeyMi(c: Context, u: Uri): Boolean = try {
    val m = android.media.MediaMetadataRetriever(); m.setDataSource(c, u)
    val w = m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
    val h = m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
    val d = m.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
    m.release()
    if (d == 90 || d == 270) w > h else h > w
} catch (_: Exception) { false }

/** Yatay kareyi ortadan 9:16 keser (dikeyse dokunmaz) */
private fun dikeyKirp(b: Bitmap): Bitmap {
    val hedef = 9f / 16f
    if (b.width.toFloat() / b.height <= hedef + 0.01f) return b
    val w = (b.height * hedef).toInt().coerceAtMost(b.width)
    return Bitmap.createBitmap(b, (b.width - w) / 2, 0, w, b.height)
}

@Composable
private fun ShortsBekle(s: JSONObject) {
    val c = LocalContext.current
    var aday by remember { mutableStateOf<Yukleme?>(null) }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    var tur by remember { mutableIntStateOf(0) }
    val donus = com.benim.kanalkocu.Telefon.donus.intValue
    val (mesgul, calistir) = rememberIs()
    LaunchedEffect(donus, tur) {
        var deneme = 0
        while (aday == null && deneme < 40) {
            deneme++
            try {
                val l = YT.sonYuklemelerim(10); hata = null
                l.firstOrNull { it.id != s.optString("kaynak") && it.yayin >= s.optLong("baslangic") - 10 * 60_000 }?.let { aday = it; return@LaunchedEffect }
            } catch (e: Exception) { hata = e; return@LaunchedEffect }
            delay(15_000)
        }
    }
    Kart {
        KartBaslik("YouTube Shorts", Icons.Rounded.ContentCut)
        val a = aday
        if (a == null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp); Spacer(Modifier.width(10.dp))
                Soluk(stringResource(R.string.sh_bekleniyor))
            }
        } else {
            Soluk(stringResource(R.string.y_buMu))
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                coil.compose.AsyncImage(a.resim, null, Modifier.width(70.dp).aspectRatio(9f / 16f).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                Spacer(Modifier.width(10.dp)); Column { Text(a.baslik, fontWeight = FontWeight.SemiBold, maxLines = 2); Soluk(Bicim.goreli(a.yayin)) }
            }
            AnaButon(stringResource(R.string.y_evetUygula), Modifier.fillMaxWidth(), mesgul = mesgul) {
                calistir {
                    hata = null
                    try {
                        val ana = Ayar.nesne("yuklemeIsi")?.optJSONObject("paket") ?: JSONObject()
                        val et = (listOf("shorts") + ana.optJSONArray("etiketler").metinler()).distinct()
                        YT.videoyaYaz(a.id, s.optString("baslik"), s.optString("aciklama"), et, s.optString("dil", "en"), emptyList())
                        val ks = s.optJSONObject("kapak")?.optString("dosya")?.let { java.io.File(it) }?.takeIf { it.exists() }?.let { f ->
                            try { YT.kapakYukle(a.id, f.readBytes()); "ok" } catch (e: Exception) { hataMetni(c, e) }
                        } ?: ""
                        sGuncelle("asama" to "bitti", "shortId" to a.id, "kapakSonuc" to ks)
                    } catch (e: Exception) { hata = e }
                }
            }
        }
        hata?.let { HataKutusu(it) { tur++ } }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IkinciButon(stringResource(R.string.y_youtubeTekrar), simge = Icons.Rounded.Upload, kucuk = true) {
                kopyala(c, s.optString("baslik")); youtubeyeGonderUri(c, Uri.parse(s.optString("klip")), s.optString("baslik"))
            }
            IkinciButon(stringResource(R.string.sh_duzenlemeyeDon), kucuk = true) { sGuncelle("asama" to "duzen") }
        }
        if (aday == null) IkinciButon(stringResource(R.string.y_yenidenAra), Modifier.padding(top = 6.dp), Icons.Rounded.Refresh, kucuk = true) { tur++ }
        Bilgi(stringResource(R.string.sh_youtubeA), Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun ShortsBitti(s: JSONObject, is_: JSONObject) {
    val c = LocalContext.current
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CheckCircle, null, tint = Renk.yesil, modifier = Modifier.size(28.dp)); Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.sh_hazir), fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Text(s.optString("baslik"), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
        val ks = s.optString("kapakSonuc")
        if (s.optBoolean("kapakEklendi")) Soluk("🖼 ✓ " + stringResource(R.string.sh_kapakIlkKoyuldu))
        if (ks == "ok") Soluk("🖼 ✓ " + stringResource(R.string.kapakUygulandi))
        else if (ks.isNotBlank()) Soluk("🖼 ⚠️ " + stringResource(R.string.sh_kapakApiOlmadi))
        Spacer(Modifier.size(8.dp))
        AnaButon(stringResource(R.string.y_studio), Modifier.fillMaxWidth(), Icons.AutoMirrored.Rounded.OpenInNew) { disariAc(c, "https://studio.youtube.com/video/${s.optString("shortId")}/edit") }
        IkinciButon(stringResource(R.string.sh_baskaShorts), Modifier.fillMaxWidth().padding(top = 8.dp), Icons.Rounded.ContentCut) {
            // Aynı videodan bir sonraki bölümle yeni Short
            val sonraki = (s.optLong("bas") + s.optLong("sure")).coerceAtMost((s.optLong("toplam") - s.optLong("sure")).coerceAtLeast(0L))
            yeniShorts(c, is_); sGuncelle("bas" to sonraki)
        }
    }
}
