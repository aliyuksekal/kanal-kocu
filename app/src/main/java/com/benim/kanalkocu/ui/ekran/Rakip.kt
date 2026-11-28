package com.benim.kanalkocu.ui.ekran

import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmark
import com.benim.kanalkocu.ui.Renk
import com.benim.kanalkocu.ui.MiniGrafik
import com.benim.kanalkocu.ui.Sekmeler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.ApiHata
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Kanal
import com.benim.kanalkocu.veri.Puan
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.hataMetni
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

fun rakipDegistir(k: Kanal): Boolean {
    val l = Ayar.rakipler
    return if (l.any { it.id == k.id }) { Ayar.rakipler = l.filter { it.id != k.id }; false }
    else { Ayar.rakipler = l + Ayar.Rakip(k.id, k.ad, k.y, k.resim); true }
}

@Composable
fun RakiplerEkrani() {
    val c = LocalContext.current; val bildir = LocalBildir.current; val g = LocalGezgin.current
    Ayar.surum
    if (!Ayar.hazir()) { KurulumCagrisi(); return }
    var girdi by remember { mutableStateOf("") }
    var benzer by remember { mutableStateOf(false) }
    var sekme by remember { mutableStateOf(Ayar.s("rakipSekme", "kanallar")) }
    var tur by remember { mutableIntStateOf(0) }
    val (mesgul, is_) = rememberIs()
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Girdi(girdi, { girdi = it }, Modifier.weight(1f), stringResource(R.string.rakipOrnek))
            Spacer(Modifier.width(8.dp))
            AnaButon("", simge = Icons.Rounded.Add, mesgul = mesgul) {
                is_ { try {
                    val k = YT.kanalBul(girdi)
                    when { k.id == Ayar.kanal -> bildir(c.getString(R.string.buSeninKanalin)); Ayar.rakipler.any { it.id == k.id } -> bildir(c.getString(R.string.zatenRakip))
                        else -> { rakipDegistir(k); bildir(c.getString(R.string.rakibeEklendi)); girdi = ""; tur++ } }
                } catch (e: Exception) { bildir(hataMetni(c, e)) } }
            }
        }
        Spacer(Modifier.size(10.dp))
        IkinciButon(stringResource(R.string.benzerKanalBul), simge = Icons.Rounded.Search, kucuk = true, cizgili = true) { benzer = true }
    }
    val sk = listOf("kanallar" to stringResource(R.string.kanallar), "patlayan" to "🔥 " + stringResource(R.string.patlayanlar))
    CipSatiri(sk, sk.first { it.first == sekme }, { it.second }) { sekme = it.first; Ayar.koy("rakipSekme", it.first) }
    val r = Ayar.rakipler
    if (r.isEmpty()) Kart { BosDurum(Icons.Rounded.Groups, stringResource(R.string.rakipYok), stringResource(R.string.rakipYokA)) }
    else if (sekme == "kanallar") {
        Yukle(r.map { it.id }, tur, yukle = { YT.kanallar(r.map { it.id }, 120).sortedByDescending { it.abone } }) { kl, yenile ->
            var sil by remember { mutableStateOf<Kanal?>(null) }
            Kart { kl.forEach { k -> Row(Modifier.fillMaxWidth().clickable { g.git(Rota.kanal(k.id)) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(k.resim); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(k.ad, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Soluk(Bicim.kisa(k.abone) + " " + stringResource(R.string.abone) + " · " + Bicim.tam(k.video) + " " + stringResource(R.string.video) + " · " + Bicim.kisa(k.izl / maxOf(1, k.video)) + " " + stringResource(R.string.ortKisa)) }
                SimgeButon(Icons.Rounded.Delete) { sil = k }
            } } }
            Soluk(stringResource(R.string.rakipUyariBilgi), Modifier.fillMaxWidth(), hiza = androidx.compose.ui.text.style.TextAlign.Center)
            sil?.let { k -> AlertDialog({ sil = null }, confirmButton = { TextButton({ rakipDegistir(k); sil = null; yenile() }) { Text(stringResource(R.string.kaldir)) } },
                dismissButton = { TextButton({ sil = null }) { Text(stringResource(R.string.y_vazgec)) } }, text = { Text(stringResource(R.string.rakipSilSor, k.ad)) }) }
        }
    } else {
        Bilgi(stringResource(R.string.patlayanA))
        Yukle(r.map { it.id }, "p", yukle = { patlayanlariBul() }) { l, _ ->
            Kart { if (l.isEmpty()) BosDurum(Icons.Rounded.TrendingUp, stringResource(R.string.patlayanYok)) else l.take(40).forEach { VideoSatir(it) } }
        }
    }
    if (benzer) BenzerKanallar { benzer = false; tur++ }
}

@Composable
private fun BenzerKanallar(kapat: () -> Unit) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    var q by remember { mutableStateOf(Ayar.nisMetni()) }
    var sonuc by remember { mutableStateOf<List<Pair<Kanal, Long>>?>(null) }
    var eklenen by remember { mutableStateOf(Ayar.rakipler.map { it.id }.toSet()) }
    val (mesgul, is_) = rememberIs()
    AltSayfa(kapat) {
        Text(stringResource(R.string.benzerKanalBul), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Soluk(stringResource(R.string.benzerA), Modifier.padding(vertical = 6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Girdi(q, { q = it }, Modifier.weight(1f), stringResource(R.string.kelimeOrnek)); Spacer(Modifier.width(8.dp))
            AnaButon("", simge = Icons.Rounded.Search, mesgul = mesgul) {
                is_ { try {
                    val son = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(System.currentTimeMillis() - 90 * 864e5.toLong())
                    val a = YT.ara(q, bolge = Ayar.bolge, siralama = "viewCount", adet = 50, sonra = son, dil = Ayar.icerikDili)
                    val say = HashMap<String, Long>(); a.videolar.forEach { say[it.kanalId] = (say[it.kanalId] ?: 0) + it.izl }
                    val idler = say.keys.filter { it != Ayar.kanal }.sortedByDescending { say[it] }.take(20)
                    sonuc = YT.kanallar(idler, 720).map { it to (say[it.id] ?: 0) }.sortedByDescending { it.second }
                } catch (e: Exception) { bildir(hataMetni(c, e)) } }
            }
        }
        sonuc?.forEach { (k, izl) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(k.resim); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(k.ad, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Soluk(Bicim.kisa(k.abone) + " " + stringResource(R.string.abone) + " · " + Bicim.kisa(izl) + " " + stringResource(R.string.izlenme) + " / 90" + stringResource(R.string.gunKisa)) }
                if (k.id in eklenen) SimgeButon(Icons.Rounded.Check, renk = Renk.yesil) {} else SimgeButon(Icons.Rounded.Add, renk = Renk.vurgu) { rakipDegistir(k); eklenen = eklenen + k.id }
            }
        }
    }
}

private class KanalVeri(val k: Kanal, val v: List<com.benim.kanalkocu.veri.Video>)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KanalEkrani(id: String) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    Yukle(id, iskelet = { Iskelet(140.dp); Iskelet(80.dp, 5) }, yukle = {
        val k = YT.kanallar(listOf(id), 60).firstOrNull() ?: throw ApiHata("bulunamadi")
        KanalVeri(k, Puan.aykiriIsaretle(YT.sonVideolar(k.y, 50, 30)))
    }) { d, _ ->
        val k = d.k; val vids = d.v
        Ayar.surum
        val rakipMi = Ayar.rakipler.any { it.id == k.id }; val benim = Ayar.kanal == k.id
        val son30 = vids.count { it.saat < 720 }; val med = Puan.medyan(vids.filter { it.saat > 72 }.map { it.izl.toDouble() })
        val saatler = DoubleArray(24); val gunler = IntArray(7)
        vids.forEach { v -> val t = Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")).apply { timeInMillis = v.yayin }; saatler[t.get(Calendar.HOUR_OF_DAY)]++; gunler[(t.get(Calendar.DAY_OF_WEEK) + 5) % 7]++ }
        val enSaat = saatler.indices.maxBy { saatler[it] }
        val etiketler = Puan.etiketTopla("", vids, emptyList()).take(30)
        var kiyas by remember { mutableStateOf<Pair<Kanal, List<com.benim.kanalkocu.veri.Video>>?>(null) }
        val (mesgul, is_) = rememberIs()
        Kart {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(k.resim, 64.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(k.ad, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Soluk(k.ozelAd + if (k.ulke.isNotBlank()) " · " + Bicim.ulke(k.ulke) else "", maxSatir = 1)
                    Text((if (k.aboneGizli) "—" else Bicim.kisa(k.abone)) + " " + stringResource(R.string.abone), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                }
                if (!benim) Box(Modifier.clip(RoundedCornerShape(50)).border(1.5.dp, Renk.vurgu, RoundedCornerShape(50)).background(if (rakipMi) Renk.vurgu.copy(alpha = .18f) else Color.Transparent)
                    .clickable { val e = rakipDegistir(k); bildir(c.getString(if (rakipMi) R.string.rakiptenCikarildi else R.string.rakibeEklendi)); e }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (rakipMi) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, null, tint = Renk.vurgu, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                        Text(stringResource(if (rakipMi) R.string.takipte else R.string.takipEt), color = Renk.vurgu, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }
                }
            }
            Spacer(Modifier.size(12.dp))
            IstatIzgara(
                { m -> Istat(Bicim.kisa(k.izl), stringResource(R.string.toplamIzlenme), m, simge = Icons.Rounded.Visibility, simgeRenk = Renk.vurgu) },
                { m -> Istat(Bicim.tam(k.video), stringResource(R.string.video), m, simge = Icons.Rounded.PlayArrow, simgeRenk = Renk.kirmizi) },
                { m -> Istat(Bicim.kisa(med), stringResource(R.string.ortalamaIzlenme), m, simge = Icons.Rounded.ShowChart, simgeRenk = Renk.pembe) },
                { m -> Istat("$son30", stringResource(R.string.son30Video), m, simge = Icons.Rounded.CalendarMonth, simgeRenk = Renk.mavi) }
            )
            val egri = vids.take(30).reversed().map { it.izl.toDouble() }
            if (egri.size >= 3) { Soluk(stringResource(R.string.sonVideoIzlenmeleri), Modifier.padding(top = 10.dp)); MiniGrafik(egri, Modifier.fillMaxWidth().height(90.dp).padding(top = 6.dp), Renk.pembe) }
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                IkinciButon("YouTube", simge = Icons.AutoMirrored.Rounded.OpenInNew, kucuk = true) { disariAc(c, "https://www.youtube.com/channel/${k.id}") }
                if (!benim) IkinciButon(stringResource(R.string.kiyasla), kucuk = true, mesgul = mesgul) {
                    is_ { try { val b = YT.kanalim() ?: throw ApiHata("bulunamadi"); kiyas = b to Puan.aykiriIsaretle(YT.sonVideolar(b.y, 30, 30)) } catch (e: Exception) { bildir(hataMetni(c, e)) } }
                }
            }
        }
        Kart {
            KartBaslik(stringResource(R.string.paylasimAliskanligi))
            Soluk(stringResource(R.string.enCokSaat, Bicim.saat(enSaat)) + " · Shorts " + Bicim.yuzde(vids.count { it.kisa } / maxOf(1, vids.size).toDouble()))
            Spacer(Modifier.size(8.dp))
            CubukGrafik(saatler.toList(), setOf(enSaat), yukseklik = 70.dp, etiketAdim = 6)
            val gunAd = (0..6).map { i -> Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK, Calendar.MONDAY); add(Calendar.DAY_OF_YEAR, i) }.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, com.benim.kanalkocu.veri.Dil.yerel()) ?: "" }
            FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { gunler.forEachIndexed { i, n -> Rozet("${gunAd[i]} $n") } }
        }
        if (etiketler.isNotEmpty()) Kart {
            KartBaslik(stringResource(R.string.enCokEtiket)) { SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, etiketler.joinToString(", ")); bildir(c.getString(R.string.kopyalandi)) } }
            val g = LocalGezgin.current
            Etiketler(etiketler) { g.git(Rota.kelime(it)) }
        }
        var sekme by remember { mutableStateOf("yeni") }
        val sk = listOf("yeni" to stringResource(R.string.enYeni), "patlayan" to "🔥 " + stringResource(R.string.patlayanlar), "populer" to stringResource(R.string.enCokIzlenen))
        Sekmeler(sk.map { it.second }, sk.indexOfFirst { it.first == sekme }.coerceAtLeast(0)) { sekme = sk[it].first }
        val liste = when (sekme) { "patlayan" -> vids.filter { it.kat >= 1.5 }.sortedByDescending { it.kat }; "populer" -> vids.sortedByDescending { it.izl }; else -> vids }
        Kart { if (liste.isEmpty()) BosDurum(Icons.Rounded.VideoLibrary, stringResource(R.string.buradaVideoYok)) else liste.take(30).forEach { VideoSatir(it, kanal = false) } }

        kiyas?.let { (b, bv) ->
            AltSayfa({ kiyas = null }) {
                Text(stringResource(R.string.kiyasla), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                val bmed = Puan.medyan(bv.filter { it.saat > 72 }.map { it.izl.toDouble() }); val b30 = bv.count { it.saat < 720 }
                @Composable fun s(ad: String, x: String, y: String) = Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { Soluk(ad, Modifier.weight(1f)); Text(x, Modifier.width(90.dp), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.End); Text(y, Modifier.width(90.dp), fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.End) }
                s("", b.ad.take(12), k.ad.take(12))
                s(stringResource(R.string.abone), Bicim.kisa(b.abone), Bicim.kisa(k.abone))
                s(stringResource(R.string.toplamIzlenme), Bicim.kisa(b.izl), Bicim.kisa(k.izl))
                s(stringResource(R.string.ortalamaIzlenme), Bicim.kisa(bmed), Bicim.kisa(med))
                s(stringResource(R.string.son30Video), "$b30", "$son30")
                s(stringResource(R.string.izlenmeAbone), "%.2f".format(bmed / maxOf(1, b.abone)), "%.2f".format(med / maxOf(1, k.abone)))
                s(stringResource(R.string.etkilesim), Bicim.yuzde(Puan.medyan(bv.map { it.etkilesim }), 1), Bicim.yuzde(Puan.medyan(vids.map { it.etkilesim }), 1))
                Bilgi(stringResource(if (son30 > b30) R.string.kiyasSiklik else R.string.kiyasIyi))
            }
        }
    }
}
