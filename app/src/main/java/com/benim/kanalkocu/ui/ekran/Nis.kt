package com.benim.kanalkocu.ui.ekran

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.CanliSonuc
import com.benim.kanalkocu.veri.Nis
import com.benim.kanalkocu.veri.NisKanal
import com.benim.kanalkocu.veri.NisVeri
import com.benim.kanalkocu.veri.NisVideo
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.tarihOku

/* ---------- Niş Bulucu ---------- */

private val KAT_ADI = mapOf("28" to R.string.k_bilim, "27" to R.string.k_egitim, "24" to R.string.k_eglence, "20" to R.string.k_oyun,
    "26" to R.string.k_nasil, "23" to R.string.k_komedi, "22" to R.string.k_blog, "10" to R.string.k_muzik, "17" to R.string.k_spor, "25" to R.string.k_haber)

private fun gunMs(gun: String): Long = tarihOku(if (gun.length == 10) gun + "T00:00:00Z" else gun)

@Composable
fun NisEkrani() {
    Ayar.surum
    var sekme by remember { mutableStateOf(Ayar.s("nisSekme", "kanal")) }
    val sk = listOf("kanal" to "🚀 " + stringResource(R.string.n_yukselen), "video" to "🔥 " + stringResource(R.string.n_patlayan), "canli" to "🔎 " + stringResource(R.string.n_canli))
    CipSatiri(sk, sk.firstOrNull { it.first == sekme } ?: sk[0], { it.second }) { sekme = it.first; Ayar.koy("nisSekme", it.first) }
    if (sekme == "canli") { CanliArama(); return }
    Yukle("nisdb", yukle = { Nis.veritabani() }) { d, _ ->
        if (d == null) Kart {
            BosDurum(Icons.Rounded.Explore, stringResource(R.string.n_dbYok), stringResource(R.string.n_dbYokA)) {
                AnaButon(stringResource(R.string.n_canli), simge = Icons.Rounded.Search) { sekme = "canli"; Ayar.koy("nisSekme", "canli") }
            }
        } else {
            Soluk(stringResource(R.string.n_guncel, Bicim.goreli(d.guncel), Bicim.tam(d.kanallar.size)), Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
            if (sekme == "video") VideoListesi(d) else KanalListesi(d)
        }
    }
}

/* ---------- Yükselen kanallar ---------- */
@Composable
private fun KanalListesi(d: NisVeri) {
    var q by remember { mutableStateOf("") }
    var konu by remember { mutableStateOf("") }
    var yas by remember { mutableIntStateOf(Ayar.s("nisYas", "0").toIntOrNull() ?: 0) }
    var bicim by remember { mutableStateOf(Ayar.s("nisBicim", "")) }
    var abone by remember { mutableIntStateOf(0) }
    var sira by remember { mutableStateOf(Ayar.s("nisSira", "puan")) }
    var goster by remember { mutableIntStateOf(60) }
    var secili by remember { mutableStateOf<NisKanal?>(null) }

    Girdi(q, { q = it; goster = 60 }, ipucu = stringResource(R.string.n_ara))
    val tumu = stringResource(R.string.tumu)
    val konuTumu = stringResource(R.string.n_konu) + ": " + tumu
    CipSatiri(listOf("") + d.konular, konu, { if (it.isEmpty()) konuTumu else it }) { konu = it; goster = 60 }
    val yaslar = listOf(0 to stringResource(R.string.n_yas) + ": " + tumu, 90 to stringResource(R.string.n_yas3), 180 to stringResource(R.string.n_yas6), 365 to stringResource(R.string.n_yas12))
    CipSatiri(yaslar, yaslar.firstOrNull { it.first == yas }, { it.second }) { yas = it.first; Ayar.koy("nisYas", "${it.first}"); goster = 60 }
    val bicimler = listOf("" to stringResource(R.string.n_bicim) + ": " + tumu, "s" to "Shorts", "u" to stringResource(R.string.n_uzun))
    CipSatiri(bicimler, bicimler.firstOrNull { it.first == bicim }, { it.second }) { bicim = it.first; Ayar.koy("nisBicim", it.first); goster = 60 }
    val aboneler = listOf(0 to stringResource(R.string.n_abone) + ": " + tumu, 1 to stringResource(R.string.n_a1), 2 to stringResource(R.string.n_a2), 3 to stringResource(R.string.n_a3))
    CipSatiri(aboneler, aboneler.firstOrNull { it.first == abone }, { it.second }) { abone = it.first; goster = 60 }
    val siralar = listOf("puan" to "⭐ " + stringResource(R.string.n_s_puan), "buyume" to "📈 " + stringResource(R.string.n_s_buyume), "oran" to "👁 " + stringResource(R.string.n_s_oran), "yeni" to "🆕 " + stringResource(R.string.n_s_yeni))
    CipSatiri(siralar, siralar.firstOrNull { it.first == sira }, { it.second }) { sira = it.first; Ayar.koy("nisSira", it.first) }

    val ql = q.trim().lowercase()
    val liste = remember(d, ql, konu, yas, bicim, abone, sira) {
        d.kanallar.filter { k ->
            (ql.isEmpty() || k.ad.lowercase().contains(ql) || k.konu.lowercase().contains(ql)) &&
                (konu.isEmpty() || k.konu == konu) &&
                (yas == 0 || k.yasGun <= yas) &&
                (bicim.isEmpty() || (bicim == "s") == k.shorts) &&
                when (abone) { 1 -> k.abone < 10_000; 2 -> k.abone in 10_000..100_000; 3 -> k.abone > 100_000; else -> true }
        }.let { l ->
            when (sira) {
                "buyume" -> l.sortedByDescending { it.gunlukAbone }
                "oran" -> l.sortedByDescending { it.izlAbone }
                "yeni" -> l.sortedBy { it.yasGun }
                else -> l.sortedByDescending { it.puan }
            }
        }
    }
    Bilgi(stringResource(R.string.n_bilgi))
    Kart {
        if (liste.isEmpty()) BosDurum(Icons.Rounded.Explore, stringResource(R.string.n_sonucYok))
        else liste.take(goster).forEach { k -> KanalSatiri(k) { secili = k } }
    }
    if (liste.size > goster) IkinciButon(stringResource(R.string.n_dahaFazla) + " (" + Bicim.tam(liste.size - goster) + ")", Modifier.fillMaxWidth()) { goster += 60 }
    secili?.let { k -> KanalDetay(k) { secili = null } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KanalSatiri(k: NisKanal, tikla: () -> Unit) {
    val e = LocalEk.current
    Row(Modifier.fillMaxWidth().clickable(onClick = tikla).padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Avatar(k.resim); Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(k.ad, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Soluk((if (k.abone > 0) Bicim.kisa(k.abone) + " " + stringResource(R.string.abone) + " · " else "") + Bicim.tam(k.video) + " " + stringResource(R.string.video).lowercase() +
                " · " + Bicim.goreli(gunMs(k.acilis)), maxSatir = 1)
            FlowRow(Modifier.padding(top = 5.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (k.gunlukAbone >= 1) Rozet("+" + Bicim.kisa(k.gunlukAbone) + " " + stringResource(R.string.n_gunlukAbone), RozetTur.YESIL)
                Rozet(Bicim.kisa(k.gunlukIzl) + " " + stringResource(R.string.n_gunlukIzl))
                if (k.shorts) Rozet("Shorts")
                if (k.konu.isNotBlank()) Rozet(k.konu)
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(Modifier.size(42.dp).clip(CircleShape).background(puanRengi(k.puan).copy(alpha = .16f)).border(1.5.dp, puanRengi(k.puan), CircleShape), contentAlignment = Alignment.Center) {
            Text("${k.puan}", color = puanRengi(k.puan), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(e.cizgi.copy(alpha = .5f)))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KanalDetay(k: NisKanal, kapat: () -> Unit) {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current; val e = LocalEk.current
    var yorum by remember(k.id) { mutableStateOf<String?>(null) }
    var takipte by remember(k.id) { mutableStateOf(Ayar.rakipler.any { it.id == k.id }) }
    val (mesgul, is_) = rememberIs()
    AltSayfa(kapat) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(k.resim, 58.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(k.ad, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Soluk(stringResource(R.string.n_acildi, Bicim.goreli(gunMs(k.acilis))) + if (k.ulke.isNotBlank()) " · " + Bicim.bayrak(k.ulke) + " " + Bicim.ulke(k.ulke) else "", maxSatir = 2)
                FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (k.konu.isNotBlank()) Rozet(k.konu)
                    KAT_ADI[k.kat]?.let { Rozet(stringResource(it)) }
                    if (k.shorts) Rozet("Shorts")
                }
            }
            PuanHalkasi(k.puan, stringResource(R.string.n_puan), 78.dp)
        }
        Spacer(Modifier.height(12.dp))
        IstatIzgara(
            { m -> Istat(if (k.abone > 0) Bicim.kisa(k.abone) else "—", stringResource(R.string.abone), m, simge = Icons.Rounded.People, simgeRenk = Renk.vurgu) },
            { m -> Istat(Bicim.kisa(k.izl), stringResource(R.string.toplamIzlenme), m, simge = Icons.Rounded.Visibility, simgeRenk = Renk.mavi) },
            { m -> Istat("+" + Bicim.kisa(k.gunlukAbone), stringResource(R.string.n_gunlukAbone), m, simge = Icons.Rounded.TrendingUp, simgeRenk = Renk.yesil) },
            { m -> Istat(Bicim.kisa(k.gunlukIzl), stringResource(R.string.n_gunlukIzl), m, simge = Icons.Rounded.Insights, simgeRenk = Renk.pembe) },
            { m -> Istat(Bicim.kisa(k.ortIzl), stringResource(R.string.n_ortIzl), m, simge = Icons.Rounded.PlayArrow, simgeRenk = Renk.turuncu) },
            { m -> Istat(Bicim.tam(k.video), stringResource(R.string.video), m, simge = Icons.Rounded.PlayArrow, simgeRenk = Renk.kirmizi) }
        )
        if (k.gecmis.size >= 3 && k.gecmis.last() > k.gecmis.first()) {
            Soluk(stringResource(R.string.n_buyume), Modifier.padding(top = 10.dp))
            MiniGrafik(k.gecmis.map { it.toDouble() }, Modifier.fillMaxWidth().height(70.dp).padding(top = 6.dp), Renk.yesil)
        }
        val r = Nis.rpm(k.kat, k.shortsOran); val gl = Nis.aylikGelir(k)
        Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(e.kart2).padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Icon(Icons.Rounded.Payments, null, tint = Renk.yesil, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Soluk(stringResource(R.string.n_rpm)); Text("$" + "%.2f".format(r.first) + " – $" + "%.2f".format(r.second), fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f)) {
                    Soluk(stringResource(R.string.n_gelir)); Text("$" + Bicim.kisa(gl.first) + " – $" + Bicim.kisa(gl.second), fontWeight = FontWeight.Bold, color = Renk.yesil)
                }
            }
            Soluk(stringResource(R.string.n_tahminiA), Modifier.padding(top = 6.dp))
        }
        Spacer(Modifier.height(12.dp))
        AnaButon(stringResource(R.string.n_aiYorum), Modifier.fillMaxWidth(), Icons.Rounded.AutoAwesome, mesgul = mesgul) {
            if (Ayar.aiAnahtar.isBlank()) { bildir(c.getString(R.string.aiGerekli)); kapat(); g.git("ayarlar") }
            else is_ { try { yorum = Nis.aiYorum(k) } catch (ex: Exception) { bildir(hataMetni(c, ex)) } }
        }
        yorum?.let { y ->
            Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).background(Renk.vurgu.copy(alpha = .08f))
                .border(1.dp, Renk.vurgu.copy(alpha = .3f), RoundedCornerShape(14.dp)).padding(12.dp)) {
                Text(y, fontSize = 14.sp, lineHeight = 21.sp)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, y); bildir(c.getString(R.string.kopyalandi)) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (Ayar.hazir()) IkinciButon(stringResource(R.string.n_kanalAnalizi), simge = Icons.Rounded.Insights, kucuk = true) { kapat(); g.git(Rota.kanal(k.id)) }
            IkinciButon(stringResource(if (takipte) R.string.takipte else R.string.n_rakipEkle), simge = if (takipte) Icons.Rounded.Check else Icons.Rounded.Add, kucuk = true) {
                val l = Ayar.rakipler
                if (takipte) Ayar.rakipler = l.filter { it.id != k.id }
                else { Ayar.rakipler = l + Ayar.Rakip(k.id, k.ad, "UU" + k.id.drop(2), k.resim); bildir(c.getString(R.string.rakibeEklendi)) }
                takipte = !takipte
            }
            IkinciButon(stringResource(R.string.n_ytAc), simge = Icons.AutoMirrored.Rounded.OpenInNew, kucuk = true) { disariAc(c, "https://www.youtube.com/channel/${k.id}") }
        }
    }
}

/* ---------- Patlayan videolar ---------- */
@Composable
private fun VideoListesi(d: NisVeri) {
    var q by remember { mutableStateOf("") }
    var konu by remember { mutableStateOf("") }
    var bicim by remember { mutableStateOf(Ayar.s("nisBicim", "")) }
    var goster by remember { mutableIntStateOf(50) }
    Girdi(q, { q = it; goster = 50 }, ipucu = stringResource(R.string.n_ara))
    val tumu = stringResource(R.string.tumu)
    val konuTumu = stringResource(R.string.n_konu) + ": " + tumu
    CipSatiri(listOf("") + d.konular, konu, { if (it.isEmpty()) konuTumu else it }) { konu = it; goster = 50 }
    val bicimler = listOf("" to stringResource(R.string.n_bicim) + ": " + tumu, "s" to "Shorts", "u" to stringResource(R.string.n_uzun))
    CipSatiri(bicimler, bicimler.firstOrNull { it.first == bicim }, { it.second }) { bicim = it.first; Ayar.koy("nisBicim", it.first); goster = 50 }
    val ql = q.trim().lowercase()
    val liste = remember(d, ql, konu, bicim) {
        d.videolar.filter { v ->
            (ql.isEmpty() || v.baslik.lowercase().contains(ql) || v.kanalAd.lowercase().contains(ql) || v.konu.lowercase().contains(ql)) &&
                (konu.isEmpty() || v.konu == konu) && (bicim.isEmpty() || (bicim == "s") == v.kisa)
        }
    }
    Bilgi(stringResource(R.string.patlayanA).substringBefore(".") + ".")
    Kart {
        if (liste.isEmpty()) BosDurum(Icons.Rounded.TrendingUp, stringResource(R.string.n_sonucYok))
        else liste.take(goster).forEach { NisVideoSatiri(it) }
    }
    if (liste.size > goster) IkinciButon(stringResource(R.string.n_dahaFazla) + " (" + Bicim.tam(liste.size - goster) + ")", Modifier.fillMaxWidth()) { goster += 50 }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NisVideoSatiri(v: NisVideo) {
    val c = LocalContext.current; val g = LocalGezgin.current
    Row(Modifier.fillMaxWidth().clickable { if (Ayar.hazir()) g.git(Rota.video(v.id)) else disariAc(c, "https://www.youtube.com/watch?v=${v.id}") }.padding(vertical = 9.dp)) {
        Kapak(v.resim, false, ust = if (v.kisa) "Shorts" else Bicim.sure(v.sure))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(v.baslik, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Soluk(v.kanalAd + " · " + Bicim.kisa(v.izl) + " " + stringResource(R.string.izlenme) + " · " + Bicim.goreli(gunMs(v.yayin)), maxSatir = 2)
            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KatRozeti(v.oran)
                Rozet(Bicim.kisa(v.abone) + " " + stringResource(R.string.abone))
                if (v.konu.isNotBlank()) Rozet(v.konu)
            }
        }
    }
}

/* ---------- Canlı arama ---------- */
@Composable
private fun CanliArama() {
    val c = LocalContext.current; val bildir = LocalBildir.current
    if (!Ayar.hazir()) { KurulumCagrisi(); return }
    var q by remember { mutableStateOf(Ayar.s("nisCanliQ")) }
    var sonuc by remember { mutableStateOf<CanliSonuc?>(null) }
    var secili by remember { mutableStateOf<NisKanal?>(null) }
    val (mesgul, is_) = rememberIs()
    val ara = {
        if (q.isNotBlank()) is_ {
            try { Ayar.koy("nisCanliQ", q.trim()); sonuc = Nis.canliAra(q) } catch (ex: Exception) { bildir(hataMetni(c, ex)) }
        }
    }
    Kart {
        Soluk(stringResource(R.string.n_canliA))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Girdi(q, { q = it }, Modifier.weight(1f), stringResource(R.string.n_canliIpucu), ara = ara)
            Spacer(Modifier.width(8.dp))
            AnaButon("", simge = Icons.Rounded.Search, mesgul = mesgul) { ara() }
        }
    }
    if (mesgul && sonuc == null) Kart { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp); Spacer(Modifier.width(10.dp)); Soluk(stringResource(R.string.n_araniyor)) } }
    val s = sonuc ?: return
    val renk = when (s.karar) { 0 -> Renk.yesil; 1 -> Renk.sari; else -> Renk.kirmizi }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(18.dp)).background(renk.copy(alpha = .12f))
        .border(1.dp, renk.copy(alpha = .45f), RoundedCornerShape(18.dp)).padding(14.dp)) {
        Text(stringResource(when (s.karar) { 0 -> R.string.n_karar0; 1 -> R.string.n_karar1; else -> R.string.n_karar2 }), fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        Cubuk(s.gencPay)
        Soluk(stringResource(R.string.n_gencPay, Bicim.yuzde(s.gencPay)), Modifier.padding(top = 6.dp))
        Soluk(stringResource(R.string.n_medyanAbone, Bicim.kisa(s.medyanAbone)))
    }
    BolumBaslik("🚀 " + stringResource(R.string.n_yukselen))
    Kart {
        if (s.kanallar.isEmpty()) BosDurum(Icons.Rounded.Explore, stringResource(R.string.n_sonucYok))
        else s.kanallar.take(20).forEach { k -> KanalSatiri(k) { secili = k } }
    }
    if (s.videolar.isNotEmpty()) {
        BolumBaslik("🔥 " + stringResource(R.string.n_patlayan))
        Kart { s.videolar.take(20).forEach { NisVideoSatiri(it) } }
    }
    secili?.let { k -> KanalDetay(k) { secili = null } }
}
