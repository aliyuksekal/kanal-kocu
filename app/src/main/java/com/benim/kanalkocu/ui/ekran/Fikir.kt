package com.benim.kanalkocu.ui.ekran

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Gemini
import com.benim.kanalkocu.veri.Istem
import com.benim.kanalkocu.veri.Puan
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.nesneler
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale

private val KATEGORILER = listOf("" to R.string.tumu, "28" to R.string.k_bilim, "27" to R.string.k_egitim, "24" to R.string.k_eglence, "20" to R.string.k_oyun,
    "26" to R.string.k_nasil, "23" to R.string.k_komedi, "22" to R.string.k_blog, "10" to R.string.k_muzik, "17" to R.string.k_spor, "25" to R.string.k_haber)

@Composable
fun FikirlerEkrani() {
    val g = LocalGezgin.current
    Ayar.surum
    if (!Ayar.hazir()) { KurulumCagrisi(); return }
    var sekme by remember { mutableStateOf(Ayar.s("fikirSekme", "ai")) }
    val sk = listOf("ai" to "✨ " + stringResource(R.string.gununFikirleri), "viral" to "🔥 " + stringResource(R.string.viralTrend), "trend" to "📈 " + stringResource(R.string.trendler), "aranan" to "🔎 " + stringResource(R.string.arananlar),
        "defter" to "📒 " + stringResource(R.string.fikirDefteri) + " (${Ayar.nesneListesi("fikirler").size})")
    CipSatiri(sk, sk.firstOrNull { it.first == sekme }, { it.second }) { if (it.first == "defter") g.git("defter") else { sekme = it.first; Ayar.koy("fikirSekme", it.first) } }
    when (sekme) { "trend" -> Trendler(); "aranan" -> Arananlar(); "viral" -> { if (aiVarMi()) TrendIcerik("yt") }; else -> GununFikirleri() }
}

private data class Fikir(val baslik: String, val neden: String, val kelime: String)

@Composable
private fun GununFikirleri() {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    if (Ayar.aiAnahtar.isBlank()) { Kart { BosDurum(Icons.Rounded.AutoAwesome, stringResource(R.string.aiGerekli), stringResource(R.string.aiGerekliA)) { AnaButon(stringResource(R.string.aiAnahtarEkle)) { g.git("ayarlar") } } }; return }
    val bugun = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(System.currentTimeMillis())
    var tur by remember { mutableIntStateOf(0) }
    Yukle(tur, iskelet = { Kart { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp); Spacer(Modifier.width(10.dp)); Soluk(stringResource(R.string.fikirUretiliyor)) } }; Iskelet(70.dp, 4) }, yukle = {
        val k = Ayar.nesne("gunlukFikir")
        if (tur == 0 && k != null && k.optString("g") == bugun && (k.optJSONArray("l")?.length() ?: 0) > 0) return@Yukle k.optJSONArray("l").nesneler().map { Fikir(it.optString("baslik"), it.optString("neden"), it.optString("kelime")) }
        coroutineScope {
            val pat = async { if (Ayar.rakipler.isNotEmpty()) try { patlayanlariBul(120) } catch (_: Exception) { emptyList() } else emptyList() }
            val tr = async { try { YT.populer(if (Ayar.bolge == "GLOBAL" || Ayar.bolge == "TR") "US" else Ayar.bolge, Ayar.s("trendKat", "28")) } catch (_: Exception) { emptyList() } }
            val tohum = Ayar.nis.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(3)
            val ar = async { tohum.map { q -> async { try { YT.oneriler(q, bolge = Ayar.bolge) } catch (_: Exception) { emptyList() } } }.flatMap { it.await() }.take(25) }
            val benim = async { try { YT.kanalim(180)?.let { Puan.aykiriIsaretle(YT.sonVideolar(it.y, 20, 120)) } ?: emptyList() } catch (_: Exception) { emptyList() } }
            val s = { l: List<com.benim.kanalkocu.veri.Video> -> l.joinToString("\n") { "- ${it.baslik} | ${Bicim.kisa(it.izl)} | ${"%.1f".format(it.kat)}x" }.ifBlank { "-" } }
            val istem = Gemini.istem(Istem.aiFikirIstem, Ayar.nisMetni(), Ayar.icerikDili, s(benim.await().take(15)), s(pat.await().take(12)),
                tr.await().filter { it.sure <= 180 }.take(15).joinToString("\n") { "- ${it.baslik} | ${Bicim.kisa(it.izl)}" }.ifBlank { "-" }, ar.await().joinToString(", ").ifBlank { "-" })
            val r = Gemini.json(istem, 1.0)
            val l = Gemini.dizi(r, "fikirler", "ideas").nesneler().map { Fikir(it.optString("baslik").ifBlank { it.optString("title") }, it.optString("neden").ifBlank { it.optString("why") }, it.optString("kelime").ifBlank { it.optString("keyword") }) }.filter { it.baslik.isNotBlank() }
            Ayar.nesneKoy("gunlukFikir", JSONObject().put("g", bugun).put("l", JSONArray(l.map { JSONObject().put("baslik", it.baslik).put("neden", it.neden).put("kelime", it.kelime) })))
            l
        }
    }) { l, _ ->
        Kart {
            KartBaslik("✨ " + stringResource(R.string.gununFikirleri)) { SimgeButon(Icons.Rounded.Refresh) { tur++ } }
            Soluk(stringResource(R.string.gununFikirA))
            l.forEach { f ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(LocalEk.current.kart2).padding(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(f.baslik, fontWeight = FontWeight.Bold)
                        if (f.neden.isNotBlank()) Soluk(f.neden, Modifier.padding(top = 3.dp))
                        if (f.kelime.isNotBlank()) Row(Modifier.padding(top = 6.dp)) { Etiketler(listOf("🔎 " + f.kelime)) { g.git(Rota.kelime(f.kelime)) } }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SimgeButon(Icons.Rounded.Book) { bildir(c.getString(if (Ayar.fikirEkle(f.baslik, f.neden)) R.string.deftereEklendi else R.string.zatenDefterde)) }
                        SimgeButon(Icons.Rounded.Description) { g.git(Rota.senaryo(f.baslik)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Trendler() {
    var bolge by remember { mutableStateOf(Ayar.s("trendBolge", "US")) }
    var kat by remember { mutableStateOf(Ayar.s("trendKat", "28")) }
    var kisa by remember { mutableStateOf(Ayar.s("trendKisa", "1") == "1") }
    val bAd = BOLGELER.associateWith { bolgeAdiDuz(it) }
    CipSatiri(BOLGELER.filter { it != "GLOBAL" }, bolge, { bAd[it] ?: it }) { bolge = it; Ayar.koy("trendBolge", it) }
    val kl = KATEGORILER.map { it.first to stringResource(it.second) }
    CipSatiri(kl, kl.firstOrNull { it.first == kat }, { it.second }) { kat = it.first; Ayar.koy("trendKat", it.first) }
    Row(Modifier.padding(vertical = 4.dp)) { Cip("⚡ " + stringResource(R.string.sadeceShorts), kisa) { kisa = !kisa; Ayar.koy("trendKisa", if (kisa) "1" else "0") } }
    Yukle(bolge, kat, kisa, yukle = { YT.populer(bolge, kat).filter { !kisa || it.sure <= 180 }.sortedByDescending { it.vph } }) { l, _ ->
        Kart { if (l.isEmpty()) BosDurum(Icons.Rounded.TrendingUp, stringResource(R.string.trendYok)) else { Soluk(stringResource(R.string.trendA)); l.forEach { VideoSatir(it, kat = false) } } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Arananlar() {
    val g = LocalGezgin.current
    var nis by remember { mutableStateOf(Ayar.nis) }
    var tur by remember { mutableIntStateOf(0) }
    Kart {
        Etiket(stringResource(R.string.nisinNe))
        Row(verticalAlignment = Alignment.CenterVertically) { Girdi(nis, { nis = it }, Modifier.weight(1f), "what if, scale comparison, space"); Spacer(Modifier.width(8.dp)); IkinciButon(stringResource(R.string.kaydet)) { Ayar.nis = nis.trim(); tur++ } }
        Soluk(stringResource(R.string.nisA), Modifier.padding(top = 6.dp))
    }
    val tohum = Ayar.nis.split(",").map { it.trim() }.filter { it.isNotBlank() }.take(6)
    if (tohum.isEmpty()) { Kart { BosDurum(Icons.Rounded.Search, stringResource(R.string.nisGir)) }; return }
    Yukle(tohum, tur, yukle = { coroutineScope { tohum.map { q -> async { q to (try { YT.oneriGenislet(q, Ayar.icerikDili, Ayar.bolge, listOf("new", "2026", "vs", "if", "in", "of", "the")).ilgili } catch (_: Exception) { emptyList() }) } }.map { it.await() } } }) { l, _ ->
        l.forEach { (q, il) -> Kart { KartBaslik(q); if (il.isEmpty()) Soluk(stringResource(R.string.veriYok)) else Etiketler(il.take(15).map { it.first }) { g.git(Rota.kelime(it)) } } }
        Soluk(stringResource(R.string.arananA), Modifier.fillMaxWidth(), hiza = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

private val DURUMLAR = listOf("yeni", "cekiliyor", "yayinda")

@Composable
fun DefterEkrani() {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    Ayar.surum
    var yeni by remember { mutableStateOf("") }
    var filtre by remember { mutableStateOf("hepsi") }
    val l = Ayar.nesneListesi("fikirler")
    Kart { Row(verticalAlignment = Alignment.CenterVertically) {
        Girdi(yeni, { yeni = it }, Modifier.weight(1f), stringResource(R.string.fikirYaz)); Spacer(Modifier.width(8.dp))
        AnaButon("", simge = Icons.Rounded.Add) { if (yeni.isNotBlank()) { Ayar.fikirEkle(yeni.trim(), ""); yeni = "" } }
    } }
    val fl = (listOf("hepsi") + DURUMLAR).map { d -> d to metin(c, "ds_$d") + " (" + (if (d == "hepsi") l.size else l.count { it.optString("d") == d }) + ")" }
    CipSatiri(fl, fl.first { it.first == filtre }, { it.second }) { filtre = it.first }
    val gor = l.withIndex().filter { filtre == "hepsi" || it.value.optString("d") == filtre }
    Kart {
        if (gor.isEmpty()) BosDurum(Icons.Rounded.Book, stringResource(R.string.defterBos), stringResource(R.string.defterBosA))
        gor.forEach { (i, f) ->
            Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(f.optString("b"), fontWeight = FontWeight.Bold)
                if (f.optString("n").isNotBlank()) Soluk(f.optString("n"))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Cip(metin(c, "ds_" + f.optString("d", "yeni")) + " ▸") { val x = l.toMutableList(); x[i] = JSONObject(f.toString()).put("d", DURUMLAR[(DURUMLAR.indexOf(f.optString("d")) + 1) % 3]); Ayar.nesneListesiKoy("fikirler", x) }
                    Cip("📝 " + stringResource(R.string.senaryo)) { g.git(Rota.senaryo(f.optString("b"))) }
                    Cip("🔧 SEO") { g.git(Rota.seo(f.optString("b"))) }
                    Cip("📋") { kopyala(c, f.optString("b")); bildir(c.getString(R.string.kopyalandi)) }
                    Cip("🗑") { Ayar.nesneListesiKoy("fikirler", l.filterIndexed { j, _ -> j != i }) }
                }
            }
        }
    }
}
