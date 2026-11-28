package com.benim.kanalkocu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.ekran.AltSayfa
import com.benim.kanalkocu.ui.ekran.Etiket
import com.benim.kanalkocu.ui.ekran.Girdi
import com.benim.kanalkocu.veri.*

/** Üst çubuktaki logo / hesap: dokununca hesap değiştirici açılır */
@Composable
fun HesapDugmesi(ac: () -> Unit) {
    val h = Hesaplar.aktif()
    val e = LocalEk.current
    Row(Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = ac).padding(end = 6.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            Logo(38.dp)
            if (h != null) Box(Modifier.align(Alignment.BottomEnd).offset(4.dp, 4.dp).clip(RoundedCornerShape(50)).background(e.zemin).padding(2.dp)) { PlatformRozeti(h.platform, 15.dp) }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(stringResource(R.string.uyg_ad), fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, maxLines = 1)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(h?.let { it.ad.ifBlank { it.kullanici } } ?: stringResource(R.string.hesapEkle), color = e.soluk, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 170.dp))
                Icon(Icons.Rounded.ExpandMore, null, tint = e.soluk, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun HesapSatiri(h: Hesap, aktif: Boolean, yonet: Boolean, sec: () -> Unit, sil: () -> Unit) {
    val e = LocalEk.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(if (aktif) Renk.vurgu.copy(alpha = .14f) else e.kart2)
            .border(1.dp, if (aktif) Renk.vurgu else Color.Transparent, RoundedCornerShape(16.dp)).clickable(onClick = sec).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HesapAvatar(h, 42.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(h.ad.ifBlank { h.kullanici }, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Soluk(platformAdi(h.platform) + (if (h.kullanici.isNotBlank()) " · " + (if (h.kullanici.startsWith("@")) h.kullanici else "@" + h.kullanici) else ""), maxSatir = 1)
        }
        if (yonet) SimgeButon(Icons.Rounded.DeleteOutline, renk = Renk.kirmizi, tikla = sil)
        else if (aktif) Icon(Icons.Rounded.CheckCircle, null, tint = Renk.vurgu)
    }
}

/** Hesap değiştirici: aynı gruptaki platform hesapları üstte, diğerleri altta */
@Composable
fun HesapSayfasi(kapat: () -> Unit) {
    val g = LocalGezgin.current
    Ayar.surum
    val (ayni, diger) = Hesaplar.gruplar()
    val aktif = Hesaplar.aktif()
    var yonet by remember { mutableStateOf(false) }
    var silinecek by remember { mutableStateOf<Hesap?>(null) }
    val sec = { h: Hesap -> if (!yonet) { Hesaplar.gec(h.id); kapat(); g.sekme("panel") } }

    AltSayfa(kapat) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.hesaplarim), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
            if (Hesaplar.liste().isNotEmpty()) IkinciButon(stringResource(if (yonet) R.string.tamam else R.string.yonet), kucuk = true) { yonet = !yonet }
        }
        if (aktif != null) {
            Etiket(stringResource(R.string.buHesabinPlatformlari) + " · " + aktif.grupAdi)
            ayni.sortedBy { listOf("yt", "ig", "tt").indexOf(it.platform) }.forEach { HesapSatiri(it, it.id == aktif.id, yonet, { sec(it) }) { silinecek = it } }
            // Grupta olmayan platformlar için hızlı ekleme
            val eksik = listOf("yt", "ig", "tt").filter { p -> ayni.none { it.platform == p } }
            if (eksik.isNotEmpty() && !yonet) Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                eksik.forEach { p ->
                    Row(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).border(1.dp, LocalEk.current.cizgi, RoundedCornerShape(14.dp)).clickable {
                        kapat(); g.git(if (p == "yt") "hesapEkle" else "sosyalBagla/$p?g=" + Rota.k(aktif.grupAdi))
                    }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        PlatformRozeti(p, 20.dp); Spacer(Modifier.width(6.dp))
                        Text("+ " + platformAdi(p), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (diger.isNotEmpty()) {
            Etiket(stringResource(R.string.digerHesaplar))
            diger.groupBy { it.grupAdi }.forEach { (grup, l) ->
                Soluk(grup, Modifier.padding(start = 4.dp, top = 6.dp))
                l.forEach { HesapSatiri(it, false, yonet, { sec(it) }) { silinecek = it } }
            }
        }
        Spacer(Modifier.height(10.dp))
        AnaButon(stringResource(R.string.hesapEkle), Modifier.fillMaxWidth(), Icons.Rounded.PersonAdd) { kapat(); g.git("hesapEkle") }
        Spacer(Modifier.height(4.dp))
        Soluk(stringResource(R.string.hesapYerelNot), Modifier.padding(top = 6.dp))
    }
    silinecek?.let { h ->
        AlertDialog({ silinecek = null }, containerColor = LocalEk.current.kart,
            title = { Text(stringResource(R.string.hesabiKaldir)) },
            text = { Text(stringResource(R.string.hesabiKaldirA, h.ad)) },
            confirmButton = { TextButton({ Hesaplar.sil(h.id); silinecek = null }) { Text(stringResource(R.string.kaldir), color = Renk.kirmizi) } },
            dismissButton = { TextButton({ silinecek = null }) { Text(stringResource(R.string.vazgec)) } })
    }
}

/** Hangi gruba (kişi / marka) ait olacağını seçtirir */
@Composable
fun GrupSecici(grup: String, degis: (String) -> Unit) {
    val adlar = Hesaplar.grupAdlari()
    Etiket(stringResource(R.string.grup))
    if (adlar.isNotEmpty()) CipSatiri(adlar, grup, { it }) { degis(it) }
    Girdi(grup, degis, ipucu = stringResource(R.string.grupIpucu))
    Soluk(stringResource(R.string.grupAciklama), Modifier.padding(top = 4.dp))
}

/** Hesap ekle: platform seçimi */
@Composable
fun HesapEkleEkrani() {
    val c = LocalContext.current; val g = LocalGezgin.current
    val (mesgul, is_) = rememberIs()
    var hata by remember { mutableStateOf<Throwable?>(null) }
    var link by remember { mutableStateOf("") }
    var grup by remember { mutableStateOf(Hesaplar.aktif()?.grupAdi ?: "") }
    val (m2, is2) = rememberIs()

    Text(stringResource(R.string.hesapEkleA), color = LocalEk.current.soluk, fontSize = 14.sp, modifier = Modifier.padding(vertical = 8.dp))
    Kart {
        KartBaslik("YouTube", null) { PlatformRozeti("yt", 24.dp) }
        Soluk(stringResource(R.string.ytGoogleA))
        Spacer(Modifier.height(10.dp))
        AnaButon(stringResource(R.string.googleHesabiEkle), Modifier.fillMaxWidth(), Icons.Rounded.AccountCircle, mesgul = mesgul) {
            hata = null; is_ { try { Hesaplar.googleEkle(c); Onbellek.temizle(); g.sekme("panel") } catch (e: Exception) { hata = e } }
        }
        Etiket(stringResource(R.string.yaKanalLinki))
        Girdi(link, { link = it }, ipucu = "youtube.com/@kanal")
        Spacer(Modifier.height(8.dp))
        IkinciButon(stringResource(R.string.kanalEkle), Modifier.fillMaxWidth(), Icons.Rounded.Link, mesgul = m2) {
            if (link.isBlank()) return@IkinciButon
            hata = null; is2 { try { Hesaplar.kanalEkle(link, grup); g.sekme("panel") } catch (e: Exception) { hata = e } }
        }
        Soluk(stringResource(R.string.kanalLinkiNot), Modifier.padding(top = 6.dp))
    }
    hata?.let { e -> Bilgi("⚠️ " + (if (e is ApiHata && e.kod == "yetki") googleHataMetni(c, e.message ?: "") else hataMetni(c, e))) }
    Kart(tikla = { g.git("sosyalBagla/ig?g=" + Rota.k(grup)) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlatformRozeti("ig", 40.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text("Instagram", fontWeight = FontWeight.Bold, fontSize = 16.sp); Soluk(stringResource(R.string.igEkleA)) }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
        }
    }
    Kart(tikla = { g.git("sosyalBagla/tt?g=" + Rota.k(grup)) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PlatformRozeti("tt", 40.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text("TikTok", fontWeight = FontWeight.Bold, fontSize = 16.sp); Soluk(stringResource(R.string.ttEkleA)) }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
        }
    }
    Kart { GrupSecici(grup) { grup = it } }
}
