package com.benim.kanalkocu.ui.ekran

import com.benim.kanalkocu.ui.LocalEk
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Visibility
import com.benim.kanalkocu.veri.Hesaplar
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.max

val AB_ULKELERI = setOf("AT", "BE", "BG", "HR", "CY", "CZ", "DK", "EE", "FI", "FR", "DE", "GR", "HU", "IE", "IT", "LV", "LT", "LU", "MT", "NL", "PL", "PT", "RO", "SK", "SI", "ES", "SE", "GB", "NO", "CH", "IS")

@Composable
fun KurulumCagrisi() {
    val g = LocalGezgin.current
    Kart(dolgu = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Renk.gradyan), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Lock, null, tint = androidx.compose.ui.graphics.Color.White, modifier = Modifier.size(30.dp)) }
            Spacer(Modifier.size(12.dp))
            Text(stringResource(R.string.kurulumGerekli), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Soluk(stringResource(R.string.kurulumGerekliA), Modifier.padding(vertical = 8.dp), hiza = TextAlign.Center)
            AnaButon(stringResource(R.string.kurulumuBaslat), Modifier.fillMaxWidth()) { g.git("kurulum") }
        }
    }
}

@Composable
fun KanalSecKarti(sonra: () -> Unit) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    var girdi by remember { mutableStateOf("") }
    val (mesgul, is_) = rememberIs()
    Kart {
        BosDurum(Icons.Rounded.VideoLibrary, stringResource(R.string.kanalSec), stringResource(R.string.kanalSecA))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Girdi(girdi, { girdi = it }, Modifier.weight(1f), stringResource(R.string.kanalGirOrnek))
            Spacer(Modifier.width(8.dp))
            AnaButon(stringResource(R.string.bul), mesgul = mesgul) { is_ { try { val k = YT.kanalBul(girdi); kanalimYap(k); sonra() } catch (e: Exception) { bildir(hataMetni(c, e)) } } }
        }
    }
}

fun kanalimYap(k: Kanal) { Ayar.kanal = k.id; Ayar.kanalAd = k.ad }

private data class PanelVeri(val kn: Kanal, val vids: List<com.benim.kanalkocu.veri.Video>)

@Composable
fun PanelEkrani() {
    val g = LocalGezgin.current; val c = LocalContext.current
    Ayar.surum
    if (!Ayar.hazir()) { KurulumCagrisi(); return }
    if (Ayar.kanal.isBlank() && !Ayar.googleBagli) { var t by remember { mutableStateOf(0) }; KanalSecKarti { t++ }; return }
    Yukle(Ayar.kanal, Ayar.hesapId, iskelet = { Iskelet(150.dp); Iskelet(90.dp, 4) }, yukle = {
        Hesaplar.esitle()
        val kn = YT.kanalim(20) ?: throw ApiHata("bulunamadi")
        YT.anlikEkle(kn); Hesaplar.kanaldanGuncelle(kn)
        PanelVeri(kn, Puan.aykiriIsaretle(YT.sonVideolar(kn.y, 30, 15)))
    }) { (kn, vids), _ ->
        val an = YT.anliklar()
        val gun = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val f7 = an.firstOrNull { it.g >= gun.format(System.currentTimeMillis() - 7 * 864e5.toLong()) && it.g < gun.format(System.currentTimeMillis()) }
        val med = Puan.medyan(vids.filter { it.saat > 72 }.map { it.izl.toDouble() })

        ProfilKarti(Hesaplar.aktif(), kn.ad, kn.ozelAd, an.takeLast(30).map { it.a.toDouble() }, { g.git(Rota.kanal(kn.id)) }) {
            val fark = { s: Long, o: Long? -> if (o == null) null else s - o }
            IstatIzgara(
                { m -> Istat(Bicim.kisa(kn.abone), stringResource(R.string.abone), m, simge = Icons.Rounded.Groups, simgeRenk = Renk.vurgu) { fark(kn.abone, f7?.a)?.let { Text((if (it >= 0) "+" else "") + Bicim.kisa(it) + " · 7" + stringResource(R.string.gunKisa), color = if (it >= 0) Renk.yesil else Renk.kirmizi, fontSize = 12.sp, fontWeight = FontWeight.Bold) } } },
                { m -> Istat(Bicim.kisa(kn.izl), stringResource(R.string.toplamIzlenme), m, simge = Icons.Rounded.Visibility, simgeRenk = Renk.mavi) { fark(kn.izl, f7?.i)?.let { Text("+" + Bicim.kisa(it) + " · 7" + stringResource(R.string.gunKisa), color = Renk.yesil, fontSize = 12.sp, fontWeight = FontWeight.Bold) } } },
                { m -> Istat(Bicim.tam(kn.video), stringResource(R.string.video), m, simge = Icons.Rounded.VideoLibrary, simgeRenk = Renk.kirmizi) },
                { m -> Istat(Bicim.kisa(med), stringResource(R.string.ortalamaIzlenme), m, simge = Icons.Rounded.Schedule, simgeRenk = Renk.pembe) }
            )
        }
        val is_ = Ayar.nesne("yuklemeIsi")
        if (is_ != null && is_.optString("asama") != "bitti") Bilgi("⏳ " + stringResource(R.string.y_bekleyenIs)) { g.git("yukle") }
        AnaButon(stringResource(R.string.yukle), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.Rounded.Upload) { g.git("yukle") }

        // Günün planı
        Kart {
            KartBaslik(stringResource(R.string.bugunPlan), Icons.Rounded.TrackChanges)
            enIyiSaatHesapla(c)?.let { (s, k) -> PlanSatir(Icons.Rounded.Schedule, stringResource(R.string.bugunSaat, Bicim.saat(s.oneri)), k) { g.git("saat") } }
            vids.firstOrNull()?.let { v ->
                PlanSatir(Icons.Rounded.TrendingUp, when { v.kat >= 1.5 -> stringResource(R.string.sonVideoIyi, "%.1f".format(v.kat)); v.kat < .7 -> stringResource(R.string.sonVideoZayif); else -> stringResource(R.string.sonVideoNormal) }, v.baslik)
                val gn = (v.saat / 24).toInt(); if (gn > 1) PlanSatir(Icons.Rounded.VideoLibrary, stringResource(R.string.yuklemeHatirlat, gn.toString()))
            }
            val pat = Ayar.nesneListesi("sonPatlayanlar")
            if (pat.isNotEmpty()) PlanSatir(Icons.Rounded.Lightbulb, stringResource(R.string.rakipPatlayan, pat.size.toString()), pat[0].optString("baslik")) { g.sekme("fikirler") }
            if (Ayar.rakipler.isEmpty()) PlanSatir(Icons.Rounded.Groups, stringResource(R.string.rakipEkleOneri)) { g.sekme("rakipler") }
        }

        // YPP + analiz
        if (Ayar.googleBagli) Analitik(kn) else {
            YppKarti(kn, null, null)
            Kart {
                KartBaslik(stringResource(R.string.derinAnaliz), Icons.Rounded.Lock)
                Soluk(stringResource(R.string.derinAnalizA)); Spacer(Modifier.size(10.dp))
                AnaButon(stringResource(R.string.googleBagla), Modifier.fillMaxWidth()) { g.git("googleBagla") }
            }
        }

        // Büyüme
        Kart {
            KartBaslik(stringResource(R.string.buyume))
            if (an.size >= 2) {
                val son = an.takeLast(60)
                Soluk(stringResource(R.string.aboneGrafik))
                CizgiGrafik(son.map { it.a.toDouble() }, sol = son.first().g.drop(5), sag = son.last().g.drop(5))
                var hedefSor by remember { mutableStateOf(false) }
                val ht = Puan.hedefTahmini(an, Ayar.hedefAbone)
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.hedef) + ": " + Bicim.tam(Ayar.hedefAbone) + " " + stringResource(R.string.abone), fontWeight = FontWeight.Bold)
                        Soluk(when { ht == null -> stringResource(R.string.tahminVeriAz); ht.gun == 0 -> stringResource(R.string.hedefTamam); ht.gun == Int.MAX_VALUE -> stringResource(R.string.tahminDurgun); else -> stringResource(R.string.tahminGun, ht.gun.toString(), "%.1f".format(ht.hiz)) })
                    }
                    IkinciButon(stringResource(R.string.degistir), kucuk = true) { hedefSor = true }
                }
                if (hedefSor) HedefDialog { hedefSor = false }
            } else Soluk(stringResource(R.string.buyumeBekle))
        }

        BolumBaslik(stringResource(R.string.sonVideolar)) { Soluk(stringResource(R.string.katAciklama)) }
        Kart { if (vids.isEmpty()) BosDurum(Icons.Rounded.VideoLibrary, stringResource(R.string.videoYok)) else vids.take(15).forEach { VideoSatir(it, kanal = false) } }
    }
}

@Composable
private fun PlanSatir(simge: androidx.compose.ui.graphics.vector.ImageVector, metin: String, alt: String = "", tikla: (() -> Unit)? = null) {
    val renk = when (simge) { Icons.Rounded.Schedule -> Renk.mavi; Icons.Rounded.Lightbulb -> Renk.sari; Icons.Rounded.Groups -> Renk.turkuaz; Icons.Rounded.VideoLibrary -> Renk.turuncu; else -> Renk.vurgu }
    Row(Modifier.fillMaxWidth().let { if (tikla != null) it.clickable(onClick = tikla) else it }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(renk.copy(alpha = .16f)), contentAlignment = Alignment.Center) { Icon(simge, null, tint = renk, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { Text(metin, fontSize = 14.sp, fontWeight = FontWeight.Medium); if (alt.isNotBlank()) Soluk(alt, maxSatir = 1) }
        if (tikla != null) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = LocalEk.current.soluk)
    }
}

@Composable
private fun HedefDialog(kapat: () -> Unit) {
    var d by remember { mutableStateOf(Ayar.hedefAbone.toString()) }
    AlertDialog(kapat, confirmButton = { TextButton({ d.toIntOrNull()?.takeIf { it > 0 }?.let { Ayar.hedefAbone = it }; kapat() }) { Text(stringResource(R.string.kaydet)) } },
        title = { Text(stringResource(R.string.hedefSor)) }, text = { Girdi(d, { d = it.filter { ch -> ch.isDigit() } }) })
}

@Composable
fun YppKarti(kn: Kanal, shorts90: Long?, saat365: Long?) {
    Kart {
        KartBaslik(stringResource(R.string.yppBaslik), Icons.Rounded.AttachMoney, Renk.yesil)
        Soluk(stringResource(R.string.yppA))
        @Composable fun satir(et: String, oran: Double, deger: String, kilit: Boolean) {
            Column(Modifier.padding(vertical = 7.dp)) {
                Row { Text(et, fontSize = 13.sp, modifier = Modifier.weight(1f)); Soluk(if (kilit) stringResource(R.string.googleGerekli) else deger) }
                Spacer(Modifier.size(5.dp)); Cubuk(if (kilit) 0.0 else oran)
            }
        }
        Text(stringResource(R.string.yppTam), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
        satir(stringResource(R.string.abone), kn.abone / 1000.0, Bicim.tam(kn.abone) + " / 1.000", false)
        satir(stringResource(R.string.shorts90), (shorts90 ?: 0) / 10e6, Bicim.kisa(shorts90 ?: 0) + " / 10M", shorts90 == null)
        Soluk(stringResource(R.string.veya), Modifier.fillMaxWidth(), hiza = TextAlign.Center)
        satir(stringResource(R.string.saat365), (saat365 ?: 0) / 4000.0, Bicim.tam(saat365 ?: 0) + " / 4.000", saat365 == null)
        Text(stringResource(R.string.yppAlt), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 12.dp))
        satir(stringResource(R.string.abone), kn.abone / 500.0, Bicim.tam(kn.abone) + " / 500", false)
        satir(stringResource(R.string.shorts90), (shorts90 ?: 0) / 3e6, Bicim.kisa(shorts90 ?: 0) + " / 3M", shorts90 == null)
        Soluk(stringResource(R.string.yppNot), Modifier.padding(top = 6.dp))
    }
}

private fun tarih(gunOnce: Int) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(System.currentTimeMillis() - gunOnce * 864e5.toLong())

private class AnalizVeri(val t: Map<String, Any?>, val o: Map<String, Any?>, val gunluk: List<Map<String, Any?>>, val ulke: List<Map<String, Any?>>,
                         val trafik: List<Map<String, Any?>>, val shorts90: Long?, val saat365: Long?)

private fun Map<String, Any?>.d(k: String) = (this[k] as? Number)?.toDouble() ?: 0.0

@Composable
private fun Analitik(kn: Kanal) {
    val c = LocalContext.current
    Yukle("analiz", iskelet = { Iskelet(120.dp, 2) }, yukle = {
        val bit = tarih(1); val bas = tarih(28)
        val M = "views,estimatedMinutesWatched,averageViewDuration,averageViewPercentage,subscribersGained,subscribersLost,likes,shares"
        coroutineScope {
            val t = async { YT.analitik(mapOf("startDate" to bas, "endDate" to bit, "metrics" to M)).firstOrNull() ?: emptyMap() }
            val o = async { YT.analitik(mapOf("startDate" to tarih(56), "endDate" to tarih(29), "metrics" to M)).firstOrNull() ?: emptyMap() }
            val gl = async { YT.analitik(mapOf("startDate" to bas, "endDate" to bit, "metrics" to "views,subscribersGained", "dimensions" to "day", "sort" to "day")) }
            val ul = async { YT.analitik(mapOf("startDate" to tarih(90), "endDate" to bit, "metrics" to "views,estimatedMinutesWatched", "dimensions" to "country", "sort" to "-views", "maxResults" to 25)) }
            val tr = async { YT.analitik(mapOf("startDate" to bas, "endDate" to bit, "metrics" to "views", "dimensions" to "insightTrafficSourceType", "sort" to "-views")) }
            val s90 = async { try { YT.analitik(mapOf("startDate" to tarih(90), "endDate" to bit, "metrics" to "views", "dimensions" to "creatorContentType")).firstOrNull { it["creatorContentType"] == "SHORTS" }?.d("views")?.toLong() ?: 0L } catch (_: Exception) { null } }
            val s365 = async { try { ((YT.analitik(mapOf("startDate" to tarih(365), "endDate" to bit, "metrics" to "estimatedMinutesWatched", "dimensions" to "creatorContentType")).firstOrNull { it["creatorContentType"] == "VIDEO_ON_DEMAND" }?.d("estimatedMinutesWatched") ?: 0.0) / 60).toLong() } catch (_: Exception) { null } }
            AnalizVeri(t.await(), o.await(), gl.await(), ul.await(), tr.await(), s90.await(), s365.await())
        }
    }) { a, _ ->
        val ulTop = max(1.0, a.ulke.sumOf { it.d("views") })
        Ayar.nesneListesiKoy("ulkeDagilimi", a.ulke.map { JSONObject().put("ulke", it["country"]).put("pay", it.d("views") / ulTop) })
        YppKarti(kn, a.shorts90, a.saat365)
        val oran = { x: Double, y: Double -> if (y == 0.0) null else (x - y) / y }
        val net = a.t.d("subscribersGained") - a.t.d("subscribersLost"); val netO = a.o.d("subscribersGained") - a.o.d("subscribersLost")
        Kart {
            KartBaslik(stringResource(R.string.son28))
            IstatIzgara(
                { m -> Istat(Bicim.kisa(a.t.d("views")), stringResource(R.string.izlenme), m) { Degisim(oran(a.t.d("views"), a.o.d("views"))) } },
                { m -> Istat(Bicim.kisa(a.t.d("estimatedMinutesWatched") / 60), stringResource(R.string.izlemeSaati), m) { Degisim(oran(a.t.d("estimatedMinutesWatched"), a.o.d("estimatedMinutesWatched"))) } },
                { m -> Istat((if (net >= 0) "+" else "") + Bicim.kisa(net), stringResource(R.string.netAbone), m) { Degisim(oran(net, netO)) } },
                { m -> Istat(Bicim.sure(a.t.d("averageViewDuration").toInt()), stringResource(R.string.ortIzleme) + " · " + a.t.d("averageViewPercentage").toInt() + "%", m) { Degisim(oran(a.t.d("averageViewPercentage"), a.o.d("averageViewPercentage"))) } }
            )
            if (a.gunluk.isNotEmpty()) { Soluk(stringResource(R.string.gunlukIzlenme), Modifier.padding(top = 10.dp)); CizgiGrafik(a.gunluk.map { it.d("views") }, sol = a.gunluk.first()["day"].toString().drop(5), sag = a.gunluk.last()["day"].toString().drop(5)) }
        }
        val abd = a.ulke.filter { it["country"] == "US" }.sumOf { it.d("views") } / ulTop
        val avr = a.ulke.filter { it["country"] in AB_ULKELERI }.sumOf { it.d("views") } / ulTop
        Kart {
            KartBaslik(stringResource(R.string.ulkeler)) { Soluk("90 " + stringResource(R.string.gun)) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Rozet("🇺🇸 " + Bicim.yuzde(abd), if (abd >= .3) RozetTur.YESIL else RozetTur.SARI); Rozet("🇪🇺 " + stringResource(R.string.avrupa) + " " + Bicim.yuzde(avr), if (avr >= .3) RozetTur.YESIL else RozetTur.SARI) }
            Spacer(Modifier.size(6.dp))
            if (a.ulke.isEmpty()) Soluk(stringResource(R.string.veriYok))
            a.ulke.take(10).forEach { YatayCubuk(Bicim.ulke(it["country"].toString()), it.d("views") / a.ulke[0].d("views"), Bicim.yuzde(it.d("views") / ulTop, 1)) }
            if (abd + avr < .4 && a.ulke.isNotEmpty()) Bilgi(stringResource(R.string.batiTavsiye))
        }
        Kart {
            KartBaslik(stringResource(R.string.trafik))
            val trTop = max(1.0, a.trafik.sumOf { it.d("views") })
            if (a.trafik.isEmpty()) Soluk(stringResource(R.string.veriYok))
            a.trafik.take(8).forEach { val k = it["insightTrafficSourceType"].toString(); YatayCubuk(metin(c, "ts_$k").let { m -> if (m == "ts_$k") k.lowercase().replace('_', ' ') else m }, it.d("views") / a.trafik[0].d("views"), Bicim.yuzde(it.d("views") / trTop, 1)) }
        }
    }
}
