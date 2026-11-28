package com.benim.kanalkocu.ui.ekran

import com.benim.kanalkocu.ui.AracSatiri
import com.benim.kanalkocu.veri.Hesaplar
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.foundation.layout.BoxWithConstraints
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.benim.kanalkocu.R
import com.benim.kanalkocu.Telefon
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Gemini
import com.benim.kanalkocu.veri.Istem
import com.benim.kanalkocu.veri.Kota
import com.benim.kanalkocu.veri.Puan
import com.benim.kanalkocu.veri.Video
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.metinler
import com.benim.kanalkocu.veri.nesneler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.sqrt

@Composable
fun AraclarEkrani() {
    val g = LocalGezgin.current
    Ayar.surum
    data class Arac(val rota: String, val simge: ImageVector, val renk: Color, val ad: Int, val alt: Int, val yeni: Boolean = false)
    val yt = Hesaplar.platform == "yt"
    val l = if (yt) listOf(
        Arac("yukle", Icons.Rounded.Upload, Color(0xFFFF4F7B), R.string.yukle, R.string.yukleK),
        Arac(Rota.seo(), Icons.Rounded.Edit, Color(0xFF8B5CF6), R.string.seoStudyo, R.string.seoStudyoK),
        Arac("kapakUret", Icons.Rounded.Brush, Color(0xFFE546C8), R.string.kapakUretici, R.string.kapakUreticiK, true),
        Arac("trend", Icons.Rounded.Whatshot, Color(0xFFFF5A1F), R.string.viralTrend, R.string.viralTrendK, true),
        Arac("videoAnaliz", Icons.Rounded.OndemandVideo, Color(0xFFEF4444), R.string.videoAnaliz, R.string.videoAnalizK),
        Arac("kapak", Icons.Rounded.Image, Color(0xFFF97316), R.string.kapakTesti, R.string.kapakTestiK),
        Arac(Rota.senaryo(), Icons.Rounded.Description, Color(0xFF06B6D4), R.string.senaryo, R.string.senaryoK),
        Arac(Rota.yorumlar(), Icons.Rounded.ChatBubble, Color(0xFF22C55E), R.string.yorumlar, R.string.yorumlarK),
        Arac("saat", Icons.Rounded.Schedule, Color(0xFF3B82F6), R.string.enIyiSaat, R.string.enIyiSaatK),
        Arac("denetim", Icons.Rounded.FactCheck, Color(0xFFEAB308), R.string.kanalDenetimi, R.string.kanalDenetimiK),
        Arac("koc", Icons.Rounded.AutoAwesome, Color(0xFFEC4899), R.string.aiKoc, R.string.aiKocK2),
        Arac("defter", Icons.Rounded.Book, Color(0xFF14B8A6), R.string.fikirDefteri, R.string.fikirDefteriK),
        Arac("ayarlar", Icons.Rounded.Settings, Color(0xFF64748B), R.string.ayarlar, R.string.ayarlarK)
    ) else listOf(
        Arac("paylas", Icons.Rounded.Upload, Color(0xFFFF4F7B), R.string.videoPaylasHazirla, R.string.paylasK, true),
        Arac("kelime", Icons.Rounded.Tag, Color(0xFF8B5CF6), R.string.hashtagArastirma, R.string.hashtagK, true),
        Arac("kapakUret", Icons.Rounded.Brush, Color(0xFFE546C8), R.string.kapakUretici, R.string.kapakUreticiK, true),
        Arac("trend", Icons.Rounded.Whatshot, Color(0xFFFF5A1F), R.string.viralTrend, R.string.viralTrendK, true),
        Arac(Rota.senaryo(), Icons.Rounded.Description, Color(0xFF06B6D4), R.string.senaryo, R.string.senaryoK),
        Arac("saat", Icons.Rounded.Schedule, Color(0xFF3B82F6), R.string.enIyiSaat, R.string.enIyiSaatK),
        Arac("koc", Icons.Rounded.AutoAwesome, Color(0xFFEC4899), R.string.aiKoc, R.string.aiKocK2),
        Arac("defter", Icons.Rounded.Book, Color(0xFF14B8A6), R.string.fikirDefteri, R.string.fikirDefteriK),
        Arac("ayarlar", Icons.Rounded.Settings, Color(0xFF64748B), R.string.ayarlar, R.string.ayarlarK)
    )
    Spacer(Modifier.size(4.dp))
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val sutun = if (maxWidth > 600.dp) 2 else 1
        Column {
            l.chunked(sutun).forEach { s ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    s.forEach { a -> AracSatiri(a.simge, a.renk, stringResource(a.ad), stringResource(a.alt), Modifier.weight(1f), a.yeni) { if (a.rota == "kelime") g.sekme("kelime") else g.git(a.rota) } }
                    if (s.size < sutun) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    if (yt) Kart {
        Row { Soluk(stringResource(R.string.kotaBugun), Modifier.weight(1f)); Text(Bicim.tam(Kota.kullanilan()) + " / 10.000", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
        Spacer(Modifier.size(6.dp)); Cubuk(Kota.kullanilan() / 10000.0)
    }
}

/* ---------- SEO Stüdyosu ---------- */
@Composable
fun SeoEkrani(param: String) {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    val tas = remember { Ayar.nesne("seoTaslak") ?: JSONObject() }
    var kelime by remember { mutableStateOf(tas.optString("kelime")) }
    var baslik by remember { mutableStateOf(tas.optString("baslik")) }
    var aciklama by remember { mutableStateOf(tas.optString("aciklama")) }
    var etiket by remember { mutableStateOf(tas.optString("etiketler")) }
    var kisa by remember { mutableStateOf(tas.optBoolean("kisa", true)) }
    LaunchedEffect(param) { if (param.isNotBlank()) { if (param.split(Regex("\\s+")).size <= 5 && param.length <= 45) kelime = param else baslik = param } }
    LaunchedEffect(kelime, baslik, aciklama, etiket, kisa) { Ayar.nesneKoy("seoTaslak", JSONObject().put("kelime", kelime).put("baslik", baslik).put("aciklama", aciklama).put("etiketler", etiket).put("kisa", kisa)) }
    val etDizi = etiket.split(Regex("[,\n]")).map { it.trim() }.filter { it.isNotEmpty() }
    val seo = Puan.seo(kelime, baslik, aciklama, etDizi, kisa) { metin(c, it) }
    var basliklar by remember { mutableStateOf<List<String>?>(null) }
    var ceviri by remember { mutableStateOf(false) }
    val (m1, is1) = rememberIs(); val (m2, is2) = rememberIs(); val (m3, is3) = rememberIs(); val (m4, is4) = rememberIs()
    val tur = if (kisa) "YouTube Shorts" else "long-form YouTube video"
    val hata = { e: Exception -> bildir(hataMetni(c, e)) }

    Kart { Row(verticalAlignment = Alignment.CenterVertically) { PuanHalkasi(seo.puan, "SEO"); Spacer(Modifier.width(14.dp)); Column { Text(puanEtiketi(seo.puan), fontWeight = FontWeight.Bold); Soluk(stringResource(R.string.seoA)) } } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) { Cip("⚡ Shorts", kisa) { kisa = true }; Cip("🎬 " + stringResource(R.string.uzunVideo), !kisa) { kisa = false } }
    Kart {
        Etiket(stringResource(R.string.hedefKelime))
        Row(verticalAlignment = Alignment.CenterVertically) { Girdi(kelime, { kelime = it }, Modifier.weight(1f), stringResource(R.string.kelimeOrnek)); Spacer(Modifier.width(8.dp)); SimgeButon(Icons.Rounded.Search) { if (kelime.isNotBlank()) g.git(Rota.kelime(kelime)) } }
        Etiket(stringResource(R.string.baslik) + " (${seo.baslikUzunluk}/100)")
        Girdi(baslik, { baslik = it.take(100) })
        Row(Modifier.padding(top = 8.dp)) { IkinciButon(stringResource(R.string.baslikUret), simge = Icons.Rounded.AutoAwesome, kucuk = true, mesgul = m1) {
            is1 { try { basliklar = Gemini.dizi(Gemini.json(Gemini.istem(Istem.aiBaslikIstem2, kelime.ifBlank { baslik }, Ayar.icerikDili, tur, baslik, Ayar.nisMetni())), "basliklar", "titles").metinler() } catch (e: Exception) { hata(e) } } } }
        Etiket(stringResource(R.string.aciklama))
        Girdi(aciklama, { aciklama = it.take(5000) }, satir = 6)
        Row(Modifier.padding(top = 8.dp)) { IkinciButon(stringResource(R.string.aciklamaYaz), simge = Icons.Rounded.AutoAwesome, kucuk = true, mesgul = m2) {
            is2 { try { aciklama = Gemini.sor(Gemini.istem(Istem.aiAciklamaIstem, baslik, kelime, Ayar.icerikDili, tur, Ayar.nisMetni(), aciklama), sicaklik = .7).trim() } catch (e: Exception) { hata(e) } } } }
        Etiket(stringResource(R.string.etiketler) + " (${seo.etiketUzunluk}/500)")
        Girdi(etiket, { etiket = it }, ipucu = stringResource(R.string.etiketOrnek), satir = 3)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IkinciButon(stringResource(R.string.etiketUretUcretsiz), simge = Icons.Rounded.Search, kucuk = true, mesgul = m3) {
                if (kelime.isBlank()) { bildir(c.getString(R.string.onceKelime)); return@IkinciButon }
                is3 { try { coroutineScope {
                    val a = async { YT.ara(kelime, bolge = Ayar.bolge, dil = Ayar.icerikDili, adet = 15) }; val gn = async { try { YT.oneriGenislet(kelime, bolge = Ayar.bolge) } catch (_: Exception) { null } }
                    val l = Puan.etiketSigdir(Puan.etiketTopla(kelime, a.await().videolar, gn.await()?.ilgili ?: emptyList()).take(40))
                    etiket = l.joinToString(", "); bildir(c.getString(R.string.etiketlerHazir, l.size.toString()))
                } } catch (e: Exception) { hata(e) } }
            }
            IkinciButon(stringResource(R.string.etiketUret), simge = Icons.Rounded.AutoAwesome, kucuk = true, mesgul = m4) {
                is4 { try { etiket = Puan.etiketSigdir(Gemini.dizi(Gemini.json(Gemini.istem(Istem.aiEtiketIstem, baslik, kelime, Ayar.icerikDili), .5), "etiketler", "tags").metinler()).joinToString(", ") } catch (e: Exception) { hata(e) } }
            }
        }
    }
    Kart { seo.maddeler.forEach { Madde(it.ok, it.metin, it.ipucu) } }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        AnaButon(stringResource(R.string.hepsiniKopyala), Modifier.weight(1f), Icons.Rounded.ContentCopy) { kopyala(c, "$baslik\n\n$aciklama\n\n${etDizi.joinToString(", ")}"); bildir(c.getString(R.string.kopyalandi)) }
        IkinciButon(stringResource(R.string.ceviriler), simge = Icons.Rounded.Translate) { if (baslik.isBlank()) bildir(c.getString(R.string.onceBaslik)) else ceviri = true }
        SimgeButon(Icons.Rounded.Delete) { kelime = ""; baslik = ""; aciklama = ""; etiket = "" }
    }
    Bilgi(stringResource(R.string.ceviriA))
    basliklar?.let { AiListe(stringResource(R.string.baslikUret), it, false, { basliklar = null }) { s -> baslik = s } }
    if (ceviri) CeviriSayfasi(baslik, aciklama) { ceviri = false }
}

private val CEVIRI_DILLERI = listOf("de" to "Deutsch", "fr" to "Français", "es" to "Español", "pt" to "Português", "it" to "Italiano", "nl" to "Nederlands", "pl" to "Polski", "tr" to "Türkçe",
    "ru" to "Русский", "ja" to "日本語", "ko" to "한국어", "hi" to "हिन्दी", "ar" to "العربية", "id" to "Bahasa Indonesia", "en" to "English")

@Composable
private fun CeviriSayfasi(baslik: String, aciklama: String, kapat: () -> Unit) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    var sec by remember { mutableStateOf(Ayar.metinListesi("ceviriDilleri").ifEmpty { listOf("de", "fr", "es", "pt", "it") }.toSet()) }
    var sonuc by remember { mutableStateOf<List<JSONObject>?>(null) }
    val (mesgul, is_) = rememberIs()
    AltSayfa(kapat) {
        Text(stringResource(R.string.ceviriler), fontWeight = FontWeight.Bold, fontSize = 18.sp); Soluk(stringResource(R.string.ceviriSec))
        Spacer(Modifier.size(8.dp))
        val adlar = CEVIRI_DILLERI.toMap()
        Etiketler(CEVIRI_DILLERI.map { it.second }, sec.mapNotNull { adlar[it] }.toSet()) { ad -> val k = CEVIRI_DILLERI.first { it.second == ad }.first; sec = if (k in sec) sec - k else sec + k; Ayar.metinListesiKoy("ceviriDilleri", sec.toList()) }
        Spacer(Modifier.size(10.dp))
        AnaButon(stringResource(R.string.cevir), Modifier.fillMaxWidth(), Icons.Rounded.AutoAwesome, mesgul) {
            is_ { try { sonuc = Gemini.dizi(Gemini.json(Gemini.istem(Istem.aiCeviriIstem, sec.joinToString(", "), baslik, aciklama), .3), "ceviriler", "translations").nesneler() } catch (e: Exception) { bildir(hataMetni(c, e)) } }
        }
        sonuc?.forEach { x ->
            val b = x.optString("baslik").ifBlank { x.optString("title") }; val a = x.optString("aciklama").ifBlank { x.optString("description") }
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(LocalEk.current.kart2).padding(10.dp)) {
                Column(Modifier.weight(1f)) { Rozet(x.optString("dil").ifBlank { x.optString("lang") }.uppercase()); Text(b, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp)); Soluk(a, maxSatir = 4) }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { SimgeButon(Icons.Rounded.Title) { kopyala(c, b); bildir(c.getString(R.string.kopyalandi)) }; SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, a); bildir(c.getString(R.string.kopyalandi)) } }
            }
        }
        if (sonuc != null) Bilgi(stringResource(R.string.ceviriNereye))
    }
}

/* ---------- Kapak testi ---------- */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KapakEkrani() {
    val c = LocalContext.current; val bildir = LocalBildir.current
    val tas = Ayar.nesne("seoTaslak")
    var resim by remember { mutableStateOf<Uri?>(null) }
    var baslik by remember { mutableStateOf(tas?.optString("baslik") ?: "") }
    var kelime by remember { mutableStateOf(tas?.optString("kelime") ?: "") }
    var shorts by remember { mutableStateOf(Ayar.s("kapakMod", "shorts") == "shorts") }
    var acik by remember { mutableStateOf(false) }
    var digerleri by remember { mutableStateOf(listOf<Video>()) }
    var analiz by remember { mutableStateOf<List<Pair<Boolean, String>>?>(null) }
    val (mesgul, is_) = rememberIs(); val (m2, is2) = rememberIs()
    var kanalim by remember { mutableStateOf<com.benim.kanalkocu.veri.Kanal?>(null) }
    LaunchedEffect(Unit) { kanalim = try { if (Ayar.hazir()) YT.kanalim(360) else null } catch (_: Exception) { null } }
    LaunchedEffect(resim, shorts) {
        val u = resim ?: return@LaunchedEffect
        analiz = withContext(Dispatchers.IO) {
            try {
                val o = BitmapFactory.Options().apply { inSampleSize = 8 }
                val b = c.contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it, null, o) }!!
                val k = android.graphics.Bitmap.createScaledBitmap(b, 64, max(1, 64 * b.height / b.width), true)
                var top = 0.0; var kare = 0.0; var doy = 0.0; val n = k.width * k.height
                for (y in 0 until k.height) for (x in 0 until k.width) { val p = k.getPixel(x, y); val r = (p shr 16) and 255; val g = (p shr 8) and 255; val bl = p and 255
                    val l = .2126 * r + .7152 * g + .0722 * bl; top += l; kare += l * l; val mx = maxOf(r, g, bl); val mn = minOf(r, g, bl); doy += if (mx > 0) (mx - mn).toDouble() / mx else 0.0 }
                val ort = top / n; val sapma = sqrt(kare / n - ort * ort); val can = doy / n; val dikey = b.height > b.width
                listOf(
                    (ort > 55 && ort < 210) to c.getString(if (ort <= 55) R.string.kpKaranlik else if (ort >= 210) R.string.kpAcik else R.string.kpParlaklikIyi),
                    (sapma > 50) to c.getString(if (sapma > 50) R.string.kpKontrastIyi else R.string.kpKontrastDusuk),
                    (can > .35) to c.getString(if (can > .35) R.string.kpRenkIyi else R.string.kpRenkSoluk),
                    (if (shorts) dikey else !dikey) to c.getString(if (shorts) (if (dikey) R.string.kpDikeyIyi else R.string.kpDikeyGerek) else (if (dikey) R.string.kpYatayGerek else R.string.kpYatayIyi))
                )
            } catch (_: Exception) { null }
        }
    }
    Kart {
        AnaButon(stringResource(R.string.kapakSec), Modifier.fillMaxWidth(), Icons.Rounded.Image, mesgul) { is_ { resim = Telefon.resimSec() ?: resim } }
        Etiket(stringResource(R.string.baslik)); Girdi(baslik, { baslik = it }, ipucu = stringResource(R.string.baslik))
        Etiket(stringResource(R.string.rakipKapaklari))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Girdi(kelime, { kelime = it }, Modifier.weight(1f), stringResource(R.string.kelimeOrnek)); Spacer(Modifier.width(8.dp))
            IkinciButon("", simge = Icons.Rounded.Refresh, mesgul = m2) { is2 { try {
                digerleri = if (kelime.isNotBlank()) YT.ara(kelime, bolge = Ayar.bolge, dil = Ayar.icerikDili, adet = 10, sure = if (shorts) "short" else null).videolar
                else YT.populer(if (Ayar.bolge == "GLOBAL") "US" else Ayar.bolge, "").filter { if (shorts) it.sure <= 180 else it.sure > 180 }
            } catch (e: Exception) { bildir(hataMetni(c, e)) } } }
        }
        Soluk(stringResource(R.string.rakipKapakA), Modifier.padding(top = 6.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        Cip("Shorts", shorts) { shorts = true; Ayar.koy("kapakMod", "shorts") }; Cip(stringResource(R.string.anaSayfa), !shorts) { shorts = false; Ayar.koy("kapakMod", "ana") }; Cip("🌓 " + stringResource(R.string.tema), acik) { acik = !acik }
    }
    // Akış önizlemesi
    data class O(val b: String, val r: Any?, val k: String, val i: String, val ben: Boolean)
    val ben = O(baslik.ifBlank { stringResource(R.string.ornekBaslik) }, resim, kanalim?.ad ?: stringResource(R.string.kanalin), "—", true)
    val oge = digerleri.take(7).map { O(it.baslik, it.resim, it.kanalAd, Bicim.kisa(it.izl), false) }.ifEmpty { (1..5).map { O(stringResource(R.string.ornekRakip) + " $it", null, "…", "", false) } }
    val hepsi = listOf(oge[0], ben) + oge.drop(1)
    val zemin = if (acik) Color.White else Color(0xFF0F0F0F); val yazi = if (acik) Color(0xFF0F0F0F) else Color(0xFFF1F1F1)
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp)).background(zemin).padding(12.dp)) {
        if (shorts) {
            Text("Shorts", color = yazi, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
            hepsi.take(6).chunked(2).forEach { s -> Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { s.forEach { o ->
                Box(Modifier.weight(1f).aspectRatio(9f / 16f).clip(RoundedCornerShape(10.dp)).background(Color(0xFF333333)).let { if (o.ben) it.border(3.dp, Renk.vurgu, RoundedCornerShape(10.dp)) else it }) {
                    AsyncImage(o.r, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    Text(o.b, Modifier.align(Alignment.BottomStart).padding(8.dp), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                } } } }
        } else hepsi.take(5).forEach { o ->
            Column(Modifier.padding(bottom = 14.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color(0xFF333333)).let { if (o.ben) it.border(3.dp, Renk.vurgu, RoundedCornerShape(12.dp)) else it }) { AsyncImage(o.r, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                Row(Modifier.padding(top = 8.dp)) {
                    AsyncImage(if (o.ben) kanalim?.resim else null, null, Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF555555)), contentScale = ContentScale.Crop); Spacer(Modifier.width(10.dp))
                    Column { Text(o.b, color = yazi, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis); Text(o.k + " · " + o.i + " " + stringResource(R.string.izlenme), color = yazi.copy(alpha = .65f), fontSize = 12.sp) }
                }
            }
        }
    }
    analiz?.let { a -> Kart { KartBaslik(stringResource(R.string.kapakAnaliz)); a.forEach { Madde(it.first, it.second) }; Soluk(stringResource(R.string.kapakIpucu), Modifier.padding(top = 6.dp)) } }
}

/* ---------- Senaryo ---------- */
@Composable
fun SenaryoEkrani(konu0: String) {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    var konu by remember { mutableStateOf(konu0) }
    var sure by remember { mutableStateOf(Ayar.s("snSure", "45").toInt()) }
    var tarz by remember { mutableStateOf(Ayar.s("snTarz", "merak")) }
    var r by remember { mutableStateOf<JSONObject?>(null) }
    val (mesgul, is_) = rememberIs()
    Kart {
        Etiket(stringResource(R.string.konu)); Girdi(konu, { konu = it }, satir = 2)
        Etiket(stringResource(R.string.sure)); CipSatiri(listOf(30, 45, 60, 180, 480), sure, { if (it < 120) "$it sn" else "${it / 60} dk" }) { sure = it; Ayar.koy("snSure", it.toString()) }
        Etiket(stringResource(R.string.tarz)); CipSatiri(listOf("merak", "egitici", "hikaye", "liste", "karsilastirma"), tarz, { metin(c, "tz_$it") }) { tarz = it; Ayar.koy("snTarz", it) }
        Spacer(Modifier.size(10.dp))
        AnaButon(stringResource(R.string.senaryoYaz), Modifier.fillMaxWidth(), Icons.Rounded.AutoAwesome, mesgul) {
            if (konu.isBlank()) { bildir(c.getString(R.string.konuYaz)); return@AnaButon }
            is_ { try { r = Gemini.json(Gemini.istem(Istem.aiSenaryoIstem, konu, sure, metin(c, "tz_$tarz"), Ayar.icerikDili, Ayar.nisMetni()), .9) } catch (e: Exception) { bildir(hataMetni(c, e)) } }
        }
    }
    r?.let { o ->
        val sahne = Gemini.dizi(o, "sahneler", "scenes").nesneler()
        val tam = sahne.joinToString("\n") { "[${it.optString("zaman").ifBlank { it.optString("time") }}] ${it.optString("anlatim").ifBlank { it.optString("voiceover") }}" }
        Kart { KartBaslik("🎣 Hook"); Text(o.optString("hook"), fontWeight = FontWeight.Bold) }
        Kart {
            KartBaslik(stringResource(R.string.senaryo)) { SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, tam); bildir(c.getString(R.string.kopyalandi)) } }
            sahne.forEach { s -> Row(Modifier.padding(vertical = 7.dp)) {
                Rozet(s.optString("zaman").ifBlank { s.optString("time") }); Spacer(Modifier.width(10.dp))
                Column { Text(s.optString("anlatim").ifBlank { s.optString("voiceover") }, fontSize = 14.sp)
                    s.optString("gorsel").ifBlank { s.optString("visual") }.takeIf { it.isNotBlank() }?.let { Soluk("🎥 $it") }
                    s.optString("ekranYazisi").ifBlank { s.optString("onscreen") }.takeIf { it.isNotBlank() }?.let { Text("🔤 $it", color = Renk.vurgu, fontSize = 12.5.sp) } }
            } }
        }
        val bl = Gemini.dizi(o, "basliklar", "titles").metinler()
        Kart { KartBaslik(stringResource(R.string.basliklar)); bl.forEach { b -> Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) { Text(b, Modifier.weight(1f)); SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, b); bildir(c.getString(R.string.kopyalandi)) } } } }
        Kart { KartBaslik(stringResource(R.string.kapakYazisi)); Etiketler(Gemini.dizi(o, "kapakYazilari", "thumbnailTexts").metinler()) { kopyala(c, it); bildir(c.getString(R.string.kopyalandi)) } }
        val ac = o.optString("aciklama").ifBlank { o.optString("description") }
        Kart { KartBaslik(stringResource(R.string.aciklama)) { SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, ac); bildir(c.getString(R.string.kopyalandi)) } }; Text(ac, fontSize = 13.sp) }
        IkinciButon(stringResource(R.string.seoyaAktar), Modifier.fillMaxWidth(), Icons.Rounded.Edit) {
            Ayar.nesneKoy("seoTaslak", JSONObject().put("kelime", o.optString("kelime").ifBlank { o.optString("keyword") }).put("baslik", bl.firstOrNull() ?: "").put("aciklama", ac)
                .put("etiketler", Gemini.dizi(o, "etiketler", "tags").metinler().joinToString(", ")).put("kisa", sure <= 60))
            g.git(Rota.seo())
        }
    }
}
