package com.benim.kanalkocu.ui.ekran

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.ApiHata
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Gemini
import com.benim.kanalkocu.veri.Istem
import com.benim.kanalkocu.veri.Kanal
import com.benim.kanalkocu.veri.Puan
import com.benim.kanalkocu.veri.Video
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.nesneler

@Composable
fun VideoAnalizGiris() {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    var q by remember { mutableStateOf("") }
    val ac = { YT.videoIdBul(q)?.let { g.git(Rota.video(it)) } ?: bildir(c.getString(R.string.gecersizLink)) }
    Kart {
        KartBaslik(stringResource(R.string.videoAnaliz))
        Soluk(stringResource(R.string.videoAnalizA)); Spacer(Modifier.size(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { Girdi(q, { q = it }, Modifier.weight(1f), "https://youtube.com/shorts/…", ara = ac); Spacer(Modifier.width(8.dp)); AnaButon(stringResource(R.string.analizEt), tikla = ac) }
    }
    Bilgi(stringResource(R.string.paylasIpucu))
}

private class VideoVeri(val v: Video, val k: Kanal?, val kat: Double?, val med: Double?)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoEkrani(id: String) {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    Yukle(id, iskelet = { Iskelet(200.dp); Iskelet(90.dp, 3) }, yukle = {
        val v = YT.videolar(listOf(id), 10).firstOrNull() ?: throw ApiHata("bulunamadi")
        val k = try { YT.kanallar(listOf(v.kanalId), 360).firstOrNull() } catch (_: Exception) { null }
        var kat: Double? = null; var med: Double? = null
        try { if (k != null) { val kv = Puan.aykiriIsaretle(YT.sonVideolar(k.y, 30, 60).filter { it.id != v.id } + v); kat = v.kat; med = Puan.medyan(kv.filter { it.kisa == v.kisa && it.saat > 72 && it.id != v.id }.map { it.izl.toDouble() }) } } catch (_: Exception) {}
        VideoVeri(v, k, kat, med)
    }) { d, _ ->
        val v = d.v
        var aiListe by remember { mutableStateOf<List<String>?>(null) }
        val (mesgul, is_) = rememberIs()
        Kart(dolgu = 0.dp) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) { AsyncImage(v.resim, null, Modifier.fillMaxSize(), contentScale = if (v.kisa) ContentScale.Fit else ContentScale.Crop) }
            Column(Modifier.padding(14.dp)) {
                Text(v.baslik, fontWeight = FontWeight.Bold, fontSize = 16.5.sp)
                Soluk(v.kanalAd + (d.k?.let { " · " + Bicim.kisa(it.abone) + " " + stringResource(R.string.abone) } ?: "") + " · " + Bicim.goreli(v.yayin), Modifier.padding(top = 4.dp))
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { d.kat?.let { KatRozeti(it) }; Rozet(if (v.kisa) "Shorts" else Bicim.sure(v.sure)); if (v.dil.isNotBlank()) Rozet(v.dil) }
            }
        }
        IstatIzgara(
            { m -> Istat(Bicim.kisa(v.izl), stringResource(R.string.izlenme), m) },
            { m -> Istat(Bicim.kisa(v.vph), stringResource(R.string.saatlikIzlenme), m) },
            { m -> Istat(Bicim.yuzde(v.etkilesim, 1), stringResource(R.string.etkilesim), m) },
            { m -> Istat(Bicim.kisa(v.beg) + " · " + Bicim.kisa(v.yor), stringResource(R.string.begeniYorum), m) }
        )
        d.kat?.let { k -> val med = Bicim.kisa(d.med ?: 0.0); Bilgi(when { k >= 1.5 -> stringResource(R.string.katYuksek, "%.1f".format(k), med); k < .7 -> stringResource(R.string.katDusuk, med); else -> stringResource(R.string.katNormal, med) }) }
        val seo = Puan.seo(v.etiketler.firstOrNull()?.lowercase() ?: "", v.baslik, v.aciklama, v.etiketler, v.kisa) { metin(c, it) }
        Kart {
            Row(verticalAlignment = Alignment.CenterVertically) { PuanHalkasi(seo.puan, "SEO"); Spacer(Modifier.width(14.dp)); Column { Text(stringResource(R.string.seoPuani) + ": " + puanEtiketi(seo.puan), fontWeight = FontWeight.Bold); Soluk(stringResource(R.string.seoVideoA)) } }
            Spacer(Modifier.size(6.dp)); seo.maddeler.forEach { Madde(it.ok, it.metin, it.ipucu) }
        }
        Kart {
            KartBaslik(stringResource(R.string.etiketler) + " (${v.etiketler.size})") { if (v.etiketler.isNotEmpty()) IkinciButon(stringResource(R.string.hepsiniKopyala), simge = Icons.Rounded.ContentCopy, kucuk = true) { kopyala(c, v.etiketler.joinToString(", ")); bildir(c.getString(R.string.kopyalandi)) } }
            if (v.etiketler.isEmpty()) Soluk(stringResource(R.string.etiketYok)) else Etiketler(v.etiketler) { g.git(Rota.kelime(it)) }
            val hash = Regex("#[\\p{L}\\d_]+").findAll(v.aciklama).map { it.value }.toList()
            if (hash.isNotEmpty()) Soluk("Hashtag: " + hash.joinToString(" "), Modifier.padding(top = 10.dp))
        }
        Kart {
            KartBaslik(stringResource(R.string.aciklama)) { SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, v.aciklama); bildir(c.getString(R.string.kopyalandi)) } }
            Box(Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState())) { Text(v.aciklama.ifBlank { "—" }, fontSize = 13.sp) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AnaButon(stringResource(R.string.youtubeAc), simge = Icons.AutoMirrored.Rounded.OpenInNew) { disariAc(c, "https://www.youtube.com/watch?v=${v.id}") }
            IkinciButon(stringResource(R.string.benzerFikir), simge = Icons.Rounded.AutoAwesome, mesgul = mesgul) {
                is_ { try {
                    val r = Gemini.json(Gemini.istem(Istem.aiBenzerIstem, v.baslik, Bicim.kisa(v.izl), Ayar.icerikDili, Ayar.nisMetni()))
                    aiListe = Gemini.dizi(r, "fikirler", "ideas").nesneler().map { it.optString("baslik").ifBlank { it.optString("title") } + (it.optString("neden").ifBlank { it.optString("why") }.let { n -> if (n.isNotBlank()) "\n— $n" else "" }) }
                } catch (e: Exception) { bildir(hataMetni(c, e)) } }
            }
            IkinciButon(stringResource(R.string.deftereEkle), simge = Icons.Rounded.Book) { bildir(c.getString(if (Ayar.fikirEkle(v.baslik, "https://youtu.be/${v.id}")) R.string.deftereEklendi else R.string.zatenDefterde)) }
            IkinciButon(stringResource(R.string.yorumlar), simge = Icons.Rounded.ChatBubble) { g.git(Rota.yorumlar(v.id)) }
            IkinciButon(stringResource(R.string.kapakAc), simge = Icons.Rounded.Image) { disariAc(c, "https://i.ytimg.com/vi/${v.id}/maxresdefault.jpg") }
            IkinciButon(stringResource(R.string.kanal), simge = Icons.Rounded.Search) { g.git(Rota.kanal(v.kanalId)) }
        }
        aiListe?.let { AiListe(stringResource(R.string.benzerFikir), it, true, { aiListe = null }) }
    }
}
