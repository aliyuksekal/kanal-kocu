package com.benim.kanalkocu.ui.ekran

import androidx.compose.material3.Icon
import com.benim.kanalkocu.ui.Bicim
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.AttachFile
import com.benim.kanalkocu.veri.Istem2
import com.benim.kanalkocu.veri.Hesaplar
import com.benim.kanalkocu.Telefon
import androidx.compose.foundation.clickable
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.ApiHata
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Dil
import com.benim.kanalkocu.veri.Gemini
import com.benim.kanalkocu.veri.Istem
import com.benim.kanalkocu.veri.Puan
import com.benim.kanalkocu.veri.Video
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.Yorum
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.metinler
import com.benim.kanalkocu.veri.nesneler
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar
import java.util.TimeZone

/* ---------- Yorumlar ---------- */
private val DURAK = "the a an and or of to in on for is are was it this that i you he she we they my your me be with at by from not no yes so but if do does did have has had just like what how why can will would very really video videos lol omg wow ve bir bu da de ne ki çok mi mı için ile gibi daha ama ben sen o biz siz onlar".split(" ").toSet()

private class YorumVeri(val vids: Map<String, Video>, val yorumlar: List<Yorum>, val benim: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YorumlarEkrani(videoId: String) {
    val c = LocalContext.current; val bildir = LocalBildir.current; val g = LocalGezgin.current
    if (!Ayar.hazir()) { KurulumCagrisi(); return }
    Yukle(videoId, yukle = {
        val vids = if (videoId.isNotBlank()) YT.videolar(listOf(videoId), 30) else { val k = YT.kanalim(120) ?: throw ApiHata("bulunamadi"); YT.sonVideolar(k.y, 8, 20).take(6) }
        val y = coroutineScope { vids.map { v -> async { try { YT.yorumlar(v.id) } catch (_: Exception) { emptyList() } } }.flatMap { it.await() } }
        val ben = Ayar.kanal
        YorumVeri(vids.associateBy { it.id }, y.filter { it.yazarKanal != ben }.sortedByDescending { it.zaman }, ben)
    }) { d, _ ->
        val yanitsiz = { y: Yorum -> d.benim !in y.yanitVerenler }
        val soru = { y: Yorum -> Regex("\\?|\\b(how|what|why|when|where|which|can you|could you|is it|are there|do you)\\b|nasıl|neden|ne zaman|nerede|hangi|(^|\\s)(mı|mi|mu|mü|mısın|misin)(\\s|$)", RegexOption.IGNORE_CASE).containsMatchIn(y.metin) }
        val sik = remember(d) { val m = HashMap<String, Int>(); d.yorumlar.forEach { y -> y.metin.lowercase().replace(Regex("[^\\p{L}\\s]"), " ").split(Regex("\\s+")).forEach { w -> if (w.length > 3 && w !in DURAK) m[w] = (m[w] ?: 0) + 1 } }; m.entries.sortedByDescending { it.value }.take(18) }
        var filtre by remember { mutableStateOf("yanitsiz") }
        var ai by remember { mutableStateOf<Pair<String, List<String>>?>(null) }
        val (mesgul, is_) = rememberIs()
        IstatIzgara(
            { m -> Istat("${d.yorumlar.size}", stringResource(R.string.yorum), m) }, { m -> Istat("${d.yorumlar.count(yanitsiz)}", stringResource(R.string.yanitsiz), m) },
            { m -> Istat("${d.yorumlar.count(soru)}", stringResource(R.string.soru), m) }, { m -> Istat("${d.vids.size}", stringResource(R.string.video), m) }
        )
        if (sik.isNotEmpty()) Kart { KartBaslik(stringResource(R.string.sikKelimeler)); Etiketler(sik.map { "${it.key} ${it.value}" }) }
        IkinciButon(stringResource(R.string.yorumdanFikir), simge = Icons.Rounded.AutoAwesome, mesgul = mesgul) {
            is_ { try {
                val r = Gemini.json(Gemini.istem(Istem.aiYorumFikirIstem, Ayar.icerikDili, d.yorumlar.take(150).joinToString("\n") { "- " + it.metin.take(200) }))
                ai = c.getString(R.string.yorumdanFikir) to Gemini.dizi(r, "fikirler", "ideas").nesneler().map { it.optString("baslik").ifBlank { it.optString("title") } + it.optString("neden").ifBlank { it.optString("why") }.let { n -> if (n.isNotBlank()) "\n— $n" else "" } }
            } catch (e: Exception) { bildir(hataMetni(c, e)) } }
        }
        val fl = listOf("yanitsiz" to stringResource(R.string.yanitsiz), "soru" to stringResource(R.string.sorular), "begeni" to stringResource(R.string.enBegenilen), "hepsi" to stringResource(R.string.hepsi))
        CipSatiri(fl, fl.first { it.first == filtre }, { it.second }) { filtre = it.first }
        val liste = when (filtre) { "yanitsiz" -> d.yorumlar.filter(yanitsiz); "soru" -> d.yorumlar.filter(soru); "begeni" -> d.yorumlar.sortedByDescending { it.beg }; else -> d.yorumlar }
        Kart {
            if (liste.isEmpty()) BosDurum(Icons.Rounded.ChatBubble, stringResource(R.string.yorumYok))
            liste.take(120).forEach { y ->
                var mesgulY by remember(y.id) { mutableStateOf(false) }
                val kapsam = rememberCoroutineScope()
                Row(Modifier.padding(vertical = 8.dp)) {
                    Avatar(y.resim, 34.dp); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(y.yazar + " · " + Bicim.goreli(y.zaman) + if (y.beg > 0) " · 👍 ${y.beg}" else "", fontSize = 12.5.sp, color = LocalEk.current.soluk)
                        Text(y.metin, fontSize = 14.sp, modifier = Modifier.padding(vertical = 3.dp))
                        if (videoId.isBlank()) Soluk("🎬 " + (d.vids[y.videoId]?.baslik ?: ""), maxSatir = 1)
                        FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Cip("↩ " + stringResource(R.string.yanitla)) { disariAc(c, "https://www.youtube.com/watch?v=${y.videoId}&lc=${y.id}") }
                            Cip(if (mesgulY) "…" else "✨ " + stringResource(R.string.yanitOner)) { if (!mesgulY) kapsam.launch { mesgulY = true; try {
                                ai = c.getString(R.string.yanitOner) to Gemini.dizi(Gemini.json(Gemini.istem(Istem.aiYanitIstem, d.vids[y.videoId]?.baslik ?: "", y.metin)), "yanitlar", "replies").metinler()
                            } catch (e: Exception) { bildir(hataMetni(c, e)) } finally { mesgulY = false } } }
                            if (soru(y)) Cip("📒") { bildir(c.getString(if (Ayar.fikirEkle(y.metin.take(140), c.getString(R.string.izleyiciSorusu))) R.string.deftereEklendi else R.string.zatenDefterde)) }
                        }
                    }
                }
            }
        }
        ai?.let { (b, l) -> AiListe(b, l, b == c.getString(R.string.yorumdanFikir), { ai = null }) }
    }
}

/* ---------- En iyi saat ---------- */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaatEkrani() {
    val c = LocalContext.current
    Ayar.surum
    val (s, kaynak) = enIyiSaatHesapla(c) ?: return
    if (Ayar.nesneListesi("ulkeDagilimi").isNotEmpty()) {
        val l = listOf("hedef" to "🎯 " + stringResource(R.string.skHedef), "izleyici" to "👥 " + stringResource(R.string.skIzleyici))
        CipSatiri(l, l.first { it.first == Ayar.saatKaynak }, { it.second }) { Ayar.saatKaynak = it.first }
    }
    Kart {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Soluk(stringResource(R.string.bugunPaylas))
            Text(Bicim.saat(s.oneri), fontSize = 44.sp, fontWeight = FontWeight.ExtraBold)
            Soluk(stringResource(R.string.turkiyeSaati) + " · " + kaynak, hiza = TextAlign.Center)
        }
        Spacer(Modifier.size(12.dp))
        CubukGrafik(s.saatler.toList(), setOf(s.oneri), (1..3).map { (s.oneri + it) % 24 }.toSet())
        Soluk(stringResource(R.string.saatGrafikA, Bicim.saat(s.zirve)), Modifier.padding(top = 8.dp))
    }
    Kart {
        KartBaslik(stringResource(R.string.oSaatteOrada))
        listOf("🇺🇸 New York" to "America/New_York", "🇺🇸 Los Angeles" to "America/Los_Angeles", "🇬🇧 London" to "Europe/London", "🇩🇪 Berlin" to "Europe/Berlin", "🇫🇷 Paris" to "Europe/Paris").forEach { (ad, tz) ->
            val t = Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")).apply { set(Calendar.HOUR_OF_DAY, s.oneri); set(Calendar.MINUTE, 0) }
            val y = Calendar.getInstance(TimeZone.getTimeZone(tz)).apply { timeInMillis = t.timeInMillis }
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) { Text(ad, Modifier.weight(1f)); Text("%02d:%02d".format(y.get(Calendar.HOUR_OF_DAY), y.get(Calendar.MINUTE)), fontWeight = FontWeight.Bold) }
        }
    }
    if (Ayar.saatKaynak != "izleyici" || Ayar.nesneListesi("ulkeDagilimi").isEmpty()) Kart {
        KartBaslik(stringResource(R.string.hedefBolgeler)); Soluk(stringResource(R.string.hedefBolgelerA)); Spacer(Modifier.size(8.dp))
        val adlar = BOLGELER.filter { it != "GLOBAL" }.associateWith { bolgeAdiDuz(it) }
        Etiketler(adlar.values.toList(), Ayar.bolgeler.mapNotNull { adlar[it] }.toSet()) { ad -> val k = adlar.entries.first { it.value == ad }.key; val b = Ayar.bolgeler.toMutableSet(); if (k in b) b.remove(k) else b.add(k); if (b.isEmpty()) b.add("US"); Ayar.bolgeler = b.toList() }
    }
    if (Ayar.hazir() && (Ayar.kanal.isNotBlank() || Ayar.googleBagli)) Yukle("saat", iskelet = {}, yukle = {
        val k = YT.kanalim(120) ?: return@Yukle emptyList<Triple<Int, Int, Double>>()
        val v = Puan.aykiriIsaretle(YT.sonVideolar(k.y, 50, 60))
        v.groupBy { Calendar.getInstance(TimeZone.getTimeZone("Europe/Istanbul")).apply { timeInMillis = it.yayin }.get(Calendar.HOUR_OF_DAY) }
            .map { (h, l) -> Triple(h, l.size, Puan.medyan(l.map { it.kat })) }.sortedByDescending { it.third }
    }) { l, _ ->
        if (l.size >= 2) Kart {
            KartBaslik(stringResource(R.string.seninVerin)); Soluk(stringResource(R.string.seninVerinA))
            l.take(8).forEach { (h, n, k) -> YatayCubuk(Bicim.saat(h) + " ($n)", k / l[0].third, "%.1fx".format(k)) }
        }
    }
}

/* ---------- Kanal denetimi ---------- */
@Composable
fun DenetimEkrani() {
    val c = LocalContext.current
    if (!Ayar.hazir()) { KurulumCagrisi(); return }
    Yukle("denetim", iskelet = { Iskelet(120.dp); Iskelet(50.dp, 6) }, yukle = {
        val k = YT.kanalim(30) ?: throw ApiHata("bulunamadi")
        val v = Puan.aykiriIsaretle(YT.sonVideolar(k.y, 50, 30))
        Triple(k, v.size, Puan.denetim(k, v, { metin(c, it) }, c.getString(R.string.karakter), c.getString(R.string.gun)))
    }) { (k, n, d), _ ->
        Kart { Row(verticalAlignment = Alignment.CenterVertically) { PuanHalkasi(d.first, stringResource(R.string.puan)); Spacer(Modifier.width(14.dp)); Column { Text(k.ad, fontWeight = FontWeight.Bold, fontSize = 17.sp); Soluk(stringResource(R.string.denetimA, n.toString())) } } }
        Kart { d.second.sortedBy { it.ok }.forEach { Madde(it.ok, it.metin, it.ipucu) } }
        AnaButon(stringResource(R.string.studyodaDuzelt), Modifier.fillMaxWidth(), Icons.AutoMirrored.Rounded.OpenInNew) { disariAc(c, "https://studio.youtube.com/channel/${k.id}/editing/details") }
        Bilgi(stringResource(R.string.denetimNot), Modifier.padding(top = 8.dp))
    }
}

/* ---------- AI Koç ---------- */
private suspend fun kocBaglami(): String {
    val p = ArrayList<String>()
    try {
        YT.kanalim(180)?.let { k ->
            val v = Puan.aykiriIsaretle(YT.sonVideolar(k.y, 20, 120))
            p.add("Channel: ${k.ad} | subscribers ${k.abone} | total views ${k.izl} | videos ${k.video}")
            p.add("Recent videos (title | views | age days | vs channel median):\n" + v.joinToString("\n") { "- ${it.baslik} | ${it.izl} | ${(it.saat / 24).toInt()} | ${"%.1f".format(it.kat)}x | ${if (it.kisa) "Short" else "Long"}" })
        }
        val pat = Ayar.nesneListesi("sonPatlayanlar"); if (pat.isNotEmpty()) p.add("Competitor outlier videos:\n" + pat.joinToString("\n") { "- ${it.optString("baslik")} (${"%.1f".format(it.optDouble("kat"))}x)" })
        val ud = Ayar.nesneListesi("ulkeDagilimi"); if (ud.isNotEmpty()) p.add("Audience countries: " + ud.take(8).joinToString(", ") { it.optString("ulke") + " " + (it.optDouble("pay") * 100).toInt() + "%" })
    } catch (_: Exception) {}
    return p.joinToString("\n\n")
}

@Composable
fun KocEkrani(ek0: String = "", metin0: String = "") {
    val c = LocalContext.current; val g = LocalGezgin.current
    Ayar.surum
    if (Ayar.aiAnahtar.isBlank()) { Sayfa { Kart { BosDurum(Icons.Rounded.AutoAwesome, stringResource(R.string.aiGerekli), stringResource(R.string.aiGerekliA)) { AnaButon(stringResource(R.string.aiAnahtarEkle)) { g.git("ayarlar") } } } }; return }
    val mesajlar = remember { mutableStateListOf<Pair<Boolean, String>>().apply { addAll(Ayar.nesneListesi("sohbet").map { (it.optString("r") == "k") to it.optString("m") }) } }
    var girdi by remember { mutableStateOf(metin0) }
    var bekliyor by remember { mutableStateOf(false) }
    var durum by remember { mutableStateOf("") }
    // Ek: "mime|uri"
    var ek by remember { mutableStateOf(ek0.takeIf { it.contains("|") }) }
    var ekSayfa by remember { mutableStateOf(false) }
    val kapsam = rememberCoroutineScope(); val liste = rememberLazyListState(); val e = LocalEk.current
    LaunchedEffect(mesajlar.size, bekliyor) { if (mesajlar.isNotEmpty()) liste.animateScrollToItem(mesajlar.size + 1) }
    LaunchedEffect(ek0) { ek0.takeIf { it.contains("|") }?.let { ekKaydet(c, it) } }
    val ekAdi = { x: String -> val u = Uri.parse(x.substringAfter("|")); (if (x.startsWith("video")) "🎬 " else "🖼 ") + (dosyaAdi(c, u) ?: u.lastPathSegment ?: "dosya") }
    val gonder = { m: String ->
        val metin = m.trim()
        val ekx = ek
        if ((metin.isNotEmpty() || ekx != null) && !bekliyor) {
            val gecmis = mesajlar.takeLast(16).map { Gemini.Mesaj(it.first, it.second) }
            val soru = metin.ifBlank { c.getString(R.string.kocEkVarsayilan) }
            mesajlar.add(true to ((if (ekx != null) "📎 " + ekAdi(ekx) + "\n" else "") + soru)); girdi = ""; ek = null; bekliyor = true
            kapsam.launch {
                try {
                    var dosya: Gemini.Dosya? = null
                    var resimler = emptyList<Pair<String, String>>()
                    if (ekx != null) {
                        val mime = ekx.substringBefore("|"); val u = Uri.parse(ekx.substringAfter("|"))
                        if (mime.startsWith("image")) resimler = listOfNotNull(resimKucult(c, u))
                        else {
                            val k = Ayar.nesneListesi("aiEkler").firstOrNull { it.optString("u") == u.toString() }
                            val onb = k?.optString("d")?.takeIf { it.isNotBlank() && System.currentTimeMillis() - k.optLong("dz") < 40 * 3_600_000L }
                            dosya = if (onb != null) Gemini.Dosya(onb, k.optString("dm", "video/mp4")) else Gemini.videoYukle(c, u, mime.replace("video/*", "video/mp4"),
                                { durum = c.getString(R.string.y_yukleniyor, it.toString()) }, { durum = c.getString(R.string.y_izliyor) }, { durum = c.getString(R.string.y_kucultuluyor, it.toString()) })
                            durum = ""
                            ekKaydet(c, ekx, dosya.takeIf { it?.dogrudan == false })
                        }
                    }
                    val h = Hesaplar.aktif()
                    val sistem = Gemini.istem(Istem.kocSistem) + Istem2.kocEk(Hesaplar.platform, h?.ad ?: "") + "\n\n" + kocBaglami()
                    val link = Regex("https?://").containsMatchIn(soru)
                    val y = try { Gemini.sor(soru, sistem = sistem, gecmis = gecmis, sicaklik = .7, dosya = dosya, ara = link, resimler = resimler).trim() }
                        catch (x: ApiHata) { if (link && x.durum == 400) Gemini.sor(soru, sistem = sistem, gecmis = gecmis, sicaklik = .7, dosya = dosya, resimler = resimler).trim() else throw x }
                    mesajlar.add(false to y)
                    Ayar.nesneListesiKoy("sohbet", mesajlar.takeLast(40).map { JSONObject().put("r", if (it.first) "k" else "a").put("m", it.second) })
                } catch (ex: Exception) { mesajlar.add(false to "⚠ " + hataMetni(c, ex)) } finally { bekliyor = false; durum = "" }
            }
        }
    }
    Column(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = liste, contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (mesajlar.isEmpty()) item { Balon(false, stringResource(R.string.kocMerhaba) + "\n\n" + stringResource(R.string.kocEkIpucu)) }
            items(mesajlar) { Balon(it.first, it.second) }
            if (bekliyor) item {
                Row(Modifier.clip(RoundedCornerShape(16.dp)).background(e.kart).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    if (durum.isNotBlank()) { Spacer(Modifier.width(10.dp)); Text(durum, fontSize = 13.sp, color = e.soluk) }
                }
            }
            item {
                val oneri = listOf("koc_s1", "koc_s2", "koc_s3", "koc_s4", "koc_s5").map { metin(c, it) }
                CipSatiri(oneri, null, { it }) { gonder(it) }
                if (mesajlar.isNotEmpty()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) { IkinciButon(stringResource(R.string.sohbetTemizle), kucuk = true, cizgili = true) { mesajlar.clear(); Ayar.nesneListesiKoy("sohbet", emptyList()) } }
            }
        }
        ek?.let { x ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(RoundedCornerShape(12.dp)).background(e.kart2).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("📎 " + ekAdi(x), Modifier.weight(1f), fontSize = 13.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Icon(Icons.Rounded.Close, null, Modifier.size(18.dp).clickable { ek = null })
            }
        }
        Row(Modifier.fillMaxWidth().background(e.zemin).padding(horizontal = 12.dp, vertical = 8.dp).navigationBarsPadding(), verticalAlignment = Alignment.CenterVertically) {
            SimgeButon(Icons.Rounded.AttachFile) { ekSayfa = true }; Spacer(Modifier.width(8.dp))
            Girdi(girdi, { girdi = it }, Modifier.weight(1f), stringResource(R.string.kocSor), satir = 1); Spacer(Modifier.width(8.dp))
            AnaButon("", simge = Icons.AutoMirrored.Rounded.Send, mesgul = bekliyor) { gonder(girdi) }
        }
    }
    if (ekSayfa) AltSayfa({ ekSayfa = false }) {
        Text(stringResource(R.string.ekle), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IkinciButon(stringResource(R.string.video), Modifier.weight(1f), Icons.Rounded.Movie) {
                ekSayfa = false; kapsam.launch { Telefon.dosyaSec(arrayOf("video/*"))?.let { u -> ek = (c.contentResolver.getType(u) ?: "video/mp4") + "|" + u; ekKaydet(c, ek!!) } }
            }
            IkinciButon(stringResource(R.string.resim), Modifier.weight(1f), Icons.Rounded.Image) {
                ekSayfa = false; kapsam.launch { Telefon.dosyaSec(arrayOf("image/*"))?.let { u -> ek = (c.contentResolver.getType(u) ?: "image/jpeg") + "|" + u; ekKaydet(c, ek!!) } }
            }
        }
        val son = Ayar.nesneListesi("aiEkler")
        if (son.isNotEmpty()) {
            Etiket(stringResource(R.string.sonEkler))
            son.forEach { o ->
                val x = o.optString("m") + "|" + o.optString("u")
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { ek = x; ekSayfa = false }.padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(ekAdi(x), Modifier.weight(1f), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Soluk(Bicim.goreli(o.optLong("z")))
                }
            }
        }
        Soluk(stringResource(R.string.kocPaylasIpucu), Modifier.padding(top = 8.dp))
    }
}

private fun dosyaAdi(c: android.content.Context, u: Uri): String? = try {
    c.contentResolver.query(u, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
} catch (_: Exception) { null }

/** Son ekler listesine yazar (en fazla 8); video Gemini'ye yüklendiyse dosya adresini de saklar */
private fun ekKaydet(c: android.content.Context, x: String, d: Gemini.Dosya? = null) {
    val u = x.substringAfter("|"); val m = x.substringBefore("|")
    val l = Ayar.nesneListesi("aiEkler").toMutableList()
    val eski = l.firstOrNull { it.optString("u") == u }
    l.removeAll { it.optString("u") == u }
    val o = JSONObject().put("u", u).put("m", m).put("z", System.currentTimeMillis())
    if (d != null) o.put("d", d.uri).put("dm", d.mime).put("dz", System.currentTimeMillis())
    else if (eski != null && eski.has("d")) o.put("d", eski.optString("d")).put("dm", eski.optString("dm")).put("dz", eski.optLong("dz"))
    l.add(0, o)
    Ayar.nesneListesiKoy("aiEkler", l.take(8))
}

@Composable
private fun Balon(ben: Boolean, metin: String) {
    val e = LocalEk.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (ben) Arrangement.End else Arrangement.Start) {
        Box(Modifier.widthIn(max = 320.dp).clip(RoundedCornerShape(18.dp)).let { if (ben) it.background(Renk.gradyan) else it.background(e.kart) }.padding(horizontal = 13.dp, vertical = 10.dp)) {
            Text(metin, color = if (ben) Color.White else e.yazi, fontSize = 14.5.sp)
        }
    }
}
