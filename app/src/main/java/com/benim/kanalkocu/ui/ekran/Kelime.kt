package com.benim.kanalkocu.ui.ekran

import com.benim.kanalkocu.ui.Renk
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.FormatListBulleted
import com.benim.kanalkocu.ui.Sekmeler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Gemini
import com.benim.kanalkocu.veri.Istem
import com.benim.kanalkocu.veri.Kota
import com.benim.kanalkocu.veri.Puan
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.metinler
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import org.json.JSONObject

@Composable
fun KelimeEkrani() {
    val g = LocalGezgin.current
    Ayar.surum
    if (!Ayar.hazir()) { KurulumCagrisi(); return }
    var q by remember { mutableStateOf("") }
    var oneriler by remember { mutableStateOf(listOf<String>()) }
    LaunchedEffect(q) { if (q.trim().length < 2) { oneriler = emptyList(); return@LaunchedEffect }; delay(250); oneriler = try { YT.oneriler(q, bolge = Ayar.bolge).take(10) } catch (_: Exception) { emptyList() } }
    val ara = { if (q.isNotBlank()) g.git(Rota.kelime(q.trim())) }
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Girdi(q, { q = it }, Modifier.weight(1f), stringResource(R.string.kelimeOrnek), ara = ara)
            Spacer(Modifier.width(8.dp)); AnaButon("", simge = Icons.Rounded.Search, tikla = ara)
        }
        val bAd = BOLGELER.associateWith { bolgeAdiDuz(it) }
        CipSatiri(BOLGELER, Ayar.bolge, { bAd[it] ?: it }) { Ayar.bolge = it }
        if (oneriler.isNotEmpty()) CipSatiri(oneriler, null, { it }) { g.git(Rota.kelime(it)) }
    }
    Bilgi(stringResource(R.string.kelimeBilgi))
    val kayitli = Ayar.nesneListesi("kayitliKelimeler"); val gecmis = Ayar.metinListesi("kelimeGecmisi")
    if (kayitli.isNotEmpty()) {
        BolumBaslik("⭐ " + stringResource(R.string.kayitliKelimeler))
        Kart { kayitli.forEach { x ->
            Row(Modifier.fillMaxWidth().clickable { g.git(Rota.kelime(x.optString("k"))) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(x.optString("k"), fontWeight = FontWeight.SemiBold); Soluk(stringResource(R.string.talep) + " " + x.optInt("talep") + " · " + stringResource(R.string.rekabet) + " " + x.optInt("rekabet") + " · " + Bicim.bayrak(x.optString("b", "US"))) }
                Rozet(x.optInt("p").toString(), if (x.optInt("p") >= 70) RozetTur.YESIL else if (x.optInt("p") >= 45) RozetTur.SARI else RozetTur.KIRMIZI)
            }
        } }
    }
    if (gecmis.isNotEmpty()) {
        BolumBaslik(stringResource(R.string.sonAramalar)) { IkinciButon(stringResource(R.string.temizle), kucuk = true) { Ayar.metinListesiKoy("kelimeGecmisi", emptyList()) } }
        Kart { Etiketler(gecmis) { g.git(Rota.kelime(it)) } }
    }
    if (kayitli.isEmpty() && gecmis.isEmpty()) Kart { BosDurum(Icons.Rounded.Search, stringResource(R.string.kelimeBos), stringResource(R.string.kelimeBosA)) }
}

@Composable
fun bolgeAdiDuz(b: String) = bolgeAdi(b)

private class KelimeVeri(val arama: YT.Arama, val genis: YT.Genis?, val kp: Puan.KelimePuani, val sans: Int?)

@Composable
fun KelimeAnalizEkrani(kw: String) {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    val bolge = Ayar.bolge; val dil = Ayar.icerikDili
    Yukle(kw, iskelet = { Kart { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp); Spacer(Modifier.width(10.dp)); Soluk(stringResource(R.string.analizEdiliyor)) } }; Iskelet(80.dp, 4) }, yukle = {
        Ayar.metinListesiKoy("kelimeGecmisi", (listOf(kw) + Ayar.metinListesi("kelimeGecmisi").filter { it != kw }).take(20))
        coroutineScope {
            val gd = async { try { YT.oneriGenislet(kw, dil, bolge) } catch (_: Exception) { null } }
            val ar = async { YT.ara(kw, bolge = bolge, dil = if (bolge == "GLOBAL") null else dil) }
            val arama = ar.await()
            val km = try { YT.kanallar(arama.videolar.map { it.kanalId }, 720).associateBy { it.id } } catch (_: Exception) { emptyMap() }
            arama.videolar.forEach { it.kanalAbone = km[it.kanalId]?.abone }
            val genis = gd.await()
            val kp = Puan.kelimePuani(kw, arama, genis)
            val benim = if (Ayar.kanal.isNotBlank() || Ayar.googleBagli) try { YT.kanalim(180)?.abone } catch (_: Exception) { null } else null
            KelimeVeri(arama, genis, kp, Puan.sansim(benim, kp))
        }
    }) { v, _ ->
        val kp = v.kp
        var kayitli by remember { mutableStateOf(Ayar.nesneListesi("kayitliKelimeler").any { it.optString("k") == kw }) }
        var sekme by remember { mutableStateOf("ilgili") }
        var aiListe by remember { mutableStateOf<List<String>?>(null) }
        val (mesgul, is_) = rememberIs()
        val ilgili = v.genis?.ilgili ?: emptyList()
        val sorular = ilgili.filter { Regex("^(how|what|why|when|where|which|who|can|is|are|does|do|will|ne |nasıl|neden|niçin|kim|hangi)", RegexOption.IGNORE_CASE).containsMatchIn(it.first) }
        Kart {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PuanHalkasi(kp.genel, "/100", 110.dp); Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) { Text(kw, fontWeight = FontWeight.Bold, fontSize = 17.sp); Soluk(bolgeAdi(bolge)); Spacer(Modifier.size(6.dp)); Rozet(puanEtiketi(kp.genel)) }
                SimgeButon(if (kayitli) Icons.Rounded.Star else Icons.Rounded.StarBorder, renk = if (kayitli) Renk.sari else null) {
                    var l = Ayar.nesneListesi("kayitliKelimeler")
                    l = if (kayitli) l.filter { it.optString("k") != kw } else listOf(JSONObject().put("k", kw).put("p", kp.genel).put("talep", kp.talep).put("rekabet", kp.rekabet).put("b", bolge)) + l
                    Ayar.nesneListesiKoy("kayitliKelimeler", l.take(200)); kayitli = !kayitli
                }
            }
            Spacer(Modifier.size(12.dp))
            Row { Text(stringResource(R.string.talep), fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("${kp.talep}", fontWeight = FontWeight.Bold) }
            Cubuk(kp.talep / 100.0, Modifier.padding(vertical = 5.dp), androidx.compose.ui.graphics.SolidColor(Renk.yesil))
            Row { Text(stringResource(R.string.rekabet), fontSize = 13.sp, modifier = Modifier.weight(1f)); Text("${kp.rekabet}", fontWeight = FontWeight.Bold) }
            Cubuk(kp.rekabet / 100.0, Modifier.padding(vertical = 5.dp), androidx.compose.ui.graphics.SolidColor(Renk.kirmizi))
            Spacer(Modifier.size(6.dp))
            IstatIzgara(
                { m -> Istat("~" + Bicim.kisa(kp.tahmin), stringResource(R.string.tahminiArama), m, simge = Icons.Rounded.Search, simgeRenk = Renk.vurgu) },
                { m -> Istat(Bicim.kisa(v.arama.toplam), stringResource(R.string.toplamSonuc), m, simge = Icons.Rounded.FormatListBulleted, simgeRenk = Renk.mavi) },
                { m -> if (v.sans != null) Istat("${v.sans}", stringResource(R.string.sansin), m, puanRengi(v.sans), simge = Icons.Rounded.TrendingUp, simgeRenk = Renk.yesil) else Istat("—", stringResource(R.string.sansin), m, simge = Icons.Rounded.TrendingUp, simgeRenk = Renk.yesil) },
                { m -> Istat(Bicim.kisa(kp.vpdMed), stringResource(R.string.gunlukIzlenmeMed), m, simge = Icons.Rounded.ShowChart, simgeRenk = Renk.pembe) }
            )
        }
        Kart {
            KartBaslik(stringResource(R.string.icgoruler), Icons.Rounded.AutoAwesome)
            val kisaOran = v.arama.videolar.count { it.kisa } * 100 / maxOf(1, v.arama.videolar.size)
            listOfNotNull(
                if (kp.kucukKanalBasari > 0) stringResource(R.string.icKucukKanal, kp.kucukKanalBasari.toString()) else null,
                stringResource(R.string.icTamEslesme, (kp.tamEslesme * 100).toInt().toString()),
                if (kp.yeniGuclu > 0) stringResource(R.string.icYeni, kp.yeniGuclu.toString()) else null,
                stringResource(R.string.icMedyan, Bicim.kisa(kp.izlMed), Bicim.kisa(kp.aboneMed)),
                if (kisaOran > 40) stringResource(R.string.icShortsCok, kisaOran.toString()) else stringResource(R.string.icShortsAz, kisaOran.toString())
            ).forEach { Text("• $it", fontSize = 13.5.sp, modifier = Modifier.padding(vertical = 4.dp)) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            AnaButon(stringResource(R.string.seoKullan), Modifier.weight(1f), Icons.Rounded.Edit) { g.git(Rota.seo(kw)) }
            IkinciButon(stringResource(R.string.baslikUret), simge = Icons.Rounded.AutoAwesome, mesgul = mesgul) {
                is_ { try {
                    val ornek = v.arama.videolar.take(8).joinToString("\n") { "- " + it.baslik + " (" + Bicim.kisa(it.izl) + ")" }
                    val r = Gemini.json(Gemini.istem(Istem.aiBaslikIstem, kw, dil, ornek, Ayar.nisMetni()))
                    aiListe = Gemini.dizi(r, "basliklar", "titles").metinler()
                } catch (e: Exception) { bildir(hataMetni(c, e)) } }
            }
            SimgeButon(Icons.Rounded.Book) { bildir(c.getString(if (Ayar.fikirEkle(kw, c.getString(R.string.kelimePuaniNot, kp.genel.toString()))) R.string.deftereEklendi else R.string.zatenDefterde)) }
        }
        val sekmeler = listOf("ilgili" to stringResource(R.string.ilgiliKelimeler) + " (${ilgili.size})", "videolar" to stringResource(R.string.enIyiVideolar), "etiket" to stringResource(R.string.etiketler), "soru" to stringResource(R.string.sorular) + " (${sorular.size})")
        Sekmeler(sekmeler.map { it.second }, sekmeler.indexOfFirst { it.first == sekme }.coerceAtLeast(0)) { sekme = sekmeler[it].first }
        Kart {
            when (sekme) {
                "ilgili", "soru" -> {
                    val l = if (sekme == "ilgili") ilgili else sorular
                    if (l.isEmpty()) Soluk(stringResource(R.string.veriYok)) else {
                        Soluk(stringResource(if (sekme == "ilgili") R.string.ilgiliA else R.string.sorularA))
                        val en = l.maxOf { it.second }.toDouble()
                        l.forEach { x -> Row(Modifier.fillMaxWidth().clickable { g.git(Rota.kelime(x.first)) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(x.first, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp); Cubuk(x.second / en, Modifier.width(70.dp)) } }
                    }
                }
                "videolar" -> v.arama.videolar.forEach { VideoSatir(it, kat = false) }
                "etiket" -> {
                    val tum = remember { Puan.etiketTopla(kw, v.arama.videolar, ilgili).take(40) }
                    val sec = remember { mutableStateListOf<String>().apply { addAll(Puan.etiketSigdir(tum)) } }
                    val secilen = tum.filter { it in sec }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Soluk(stringResource(R.string.etiketSec, secilen.joinToString(",").length.toString()), Modifier.weight(1f))
                        IkinciButon(stringResource(R.string.kopyala), simge = Icons.Rounded.ContentCopy, kucuk = true) { kopyala(c, secilen.joinToString(", ")); bildir(c.getString(R.string.kopyalandi)) }
                    }
                    Soluk(stringResource(R.string.etiketIpucu), Modifier.padding(top = 4.dp))
                    Spacer(Modifier.size(8.dp))
                    // Dokun: o etiketi kopyala · Basılı tut: toplu kopyaya ekle/çıkar
                    Etiketler(tum, sec.toSet(), uzunBas = { if (it in sec) sec.remove(it) else sec.add(it) }) {
                        kopyala(c, it); bildir(c.getString(R.string.kopyalandi) + ": " + it)
                    }
                }
            }
        }
        Soluk(stringResource(R.string.kotaBilgi, Bicim.tam(10000 - Kota.kullanilan())), Modifier.fillMaxWidth(), hiza = androidx.compose.ui.text.style.TextAlign.Center)
        aiListe?.let { AiListe(stringResource(R.string.baslikUret), it, true, { aiListe = null }) }
    }
}
