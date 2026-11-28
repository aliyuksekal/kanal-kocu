package com.benim.kanalkocu.ui.ekran

import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.PlayArrow
import com.benim.kanalkocu.veri.Hesaplar
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.BuildConfig
import com.benim.kanalkocu.R
import com.benim.kanalkocu.Telefon
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.Ag
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Bekci
import com.benim.kanalkocu.veri.Dil
import com.benim.kanalkocu.veri.Gemini
import com.benim.kanalkocu.veri.Kanal
import com.benim.kanalkocu.veri.Kota
import com.benim.kanalkocu.veri.Onbellek
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.Yetki
import com.benim.kanalkocu.veri.googleHataMetni
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.kanalDuzle
import com.benim.kanalkocu.veri.nesneler
import kotlinx.coroutines.launch

const val SHA1 = "94:05:84:52:98:9D:4C:5D:18:07:0D:77:3A:25:9E:6D:54:0A:38:F8"
const val PAKET = "com.benim.kanalkocu"
private const val L_PROJE = "https://console.cloud.google.com/projectcreate"
private const val L_DATA = "https://console.cloud.google.com/apis/library/youtube.googleapis.com"
private const val L_ANALYTICS = "https://console.cloud.google.com/apis/library/youtubeanalytics.googleapis.com"
private const val L_KIMLIK = "https://console.cloud.google.com/apis/credentials"
private const val L_IZIN = "https://console.cloud.google.com/auth/overview"
private const val L_KITLE = "https://console.cloud.google.com/auth/audience"
private const val L_ISTEMCI = "https://console.cloud.google.com/auth/clients"
private const val L_AI = "https://aistudio.google.com/apikey"

@Composable
private fun Link(adres: String, metin: String) { val c = LocalContext.current; IkinciButon(metin, simge = Icons.AutoMirrored.Rounded.OpenInNew, kucuk = true, cizgili = true) { disariAc(c, adres) } }

@Composable
private fun KopyaSatir(m: String) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(10.dp)).background(LocalEk.current.kart2).padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(m, Modifier.weight(1f), fontFamily = FontFamily.Monospace, fontSize = 12.5.sp); SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, m); bildir(c.getString(R.string.kopyalandi)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoogleAdimlari() {
    Adim(1, stringResource(R.string.g0)) { Link(L_PROJE, stringResource(R.string.projeOlustur)) }
    Adim(2, stringResource(R.string.g1)) { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Link(L_DATA, "YouTube Data API v3"); Link(L_ANALYTICS, "YouTube Analytics API") } }
    Adim(3, stringResource(R.string.g2)) { Link(L_IZIN, stringResource(R.string.izinEkrani)) }
    Adim(4, stringResource(R.string.g3)) { Link(L_KITLE, stringResource(R.string.testKullanicilari)) }
    Adim(5, stringResource(R.string.g4)) { Link(L_ISTEMCI, stringResource(R.string.istemciler)); KopyaSatir(PAKET); KopyaSatir(SHA1) }
    Adim(6, stringResource(R.string.g5))
}

/** Google'a bağlanır, kanalı otomatik bulur. Hata metni döner (başarılıysa null). */
suspend fun googleBaglan(c: android.content.Context): Pair<Kanal?, String?> {
    return try {
        Yetki.unut(); Hesaplar.googleBagla(c); Onbellek.temizle()
        val k = try { YT.al("channels", mapOf("part" to YT.PARCA_KANAL, "mine" to "true"), 0, true).optJSONArray("items").nesneler().firstOrNull()?.let { kanalDuzle(it) } }
                catch (e: Exception) { return null to hataMetni(c, e) }
        if (k != null) { kanalimYap(k); Hesaplar.kanaldanGuncelle(k) }
        k to null
    } catch (e: Exception) { null to googleHataMetni(c, e.message ?: "") }
}

@Composable
fun GoogleBaglaEkrani() {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    Ayar.surum
    var hata by remember { mutableStateOf<String?>(null) }
    val (mesgul, calistir) = rememberIs()
    Kart {
        KartBaslik(stringResource(R.string.googleBagla)); Soluk(stringResource(R.string.googleNeden))
        if (Ayar.googleBagli) Bilgi("✅ " + stringResource(R.string.googleBagliDurum))
        Spacer(Modifier.size(8.dp)); GoogleAdimlari()
        AnaButon(stringResource(R.string.googleIleBaglan), Modifier.fillMaxWidth().padding(top = 6.dp), mesgul = mesgul) {
            calistir { val (k, h) = googleBaglan(c); hata = h; if (h == null) { bildir(if (k != null) c.getString(R.string.kanalBulundu, k.ad) else c.getString(R.string.googleBaglandi)); g.geri() } }
        }
        hata?.let { Box(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(Renk.kirmizi.copy(.1f)).padding(12.dp)) { Text(it, fontSize = 14.sp) } }
        if (Ayar.googleBagli) IkinciButon(stringResource(R.string.baglantiKes), Modifier.fillMaxWidth().padding(top = 8.dp), cizgili = true) { Ayar.googleBagli = false; Ayar.nesneKoy("ulkeDagilimi", null); Yetki.unut() }
        Soluk(stringResource(R.string.googleNot), Modifier.padding(top = 10.dp))
    }
}

/* ---------- Kurulum sihirbazı ---------- */
@Composable
fun KurulumEkrani() {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    var adim by remember { mutableStateOf(if (Ayar.hazir()) (if (Ayar.kanal.isNotBlank()) 3 else 2) else 1) }
    var anahtarYolu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
        (1..4).forEach { i -> Box(Modifier.padding(3.dp).height(8.dp).width(if (i == adim) 22.dp else 8.dp).clip(RoundedCornerShape(50)).background(if (i == adim) Renk.vurgu else LocalEk.current.cizgi)) }
    }
    when {
        adim == 1 && !anahtarYolu -> {
            var hata by remember { mutableStateOf<String?>(null) }
            val (mesgul, calistir) = rememberIs()
            Kart {
                KartBaslik("1. " + stringResource(R.string.girisBaslik)); Soluk(stringResource(R.string.girisNeden)); Spacer(Modifier.size(8.dp))
                GoogleAdimlari()
                AnaButon(stringResource(R.string.googleIleBaglan), Modifier.fillMaxWidth().padding(top = 6.dp), mesgul = mesgul) {
                    calistir { val (k, h) = googleBaglan(c); hata = h; if (h == null) { k?.let { bildir(c.getString(R.string.kanalBulundu, it.ad)) }; adim = if (k != null) 3 else 2 } }
                }
                hata?.let { Box(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(Renk.kirmizi.copy(.1f)).padding(12.dp)) { Text(it, fontSize = 14.sp) } }
                Soluk(stringResource(R.string.googleNot), Modifier.padding(top = 10.dp))
            }
            IkinciButon(stringResource(R.string.apiYedek), Modifier.fillMaxWidth(), cizgili = true) { anahtarYolu = true }
        }
        adim == 1 -> AnahtarKarti(stringResource(R.string.apiAnahtari), stringResource(R.string.apiNeden), Ayar.anahtar, ::apiDene, { Ayar.anahtar = it; adim = if (Ayar.kanal.isNotBlank()) 3 else 2 }) { ApiAdimlari() }
        adim == 2 -> {
            var q by remember { mutableStateOf("") }
            var bulunan by remember { mutableStateOf<Kanal?>(null) }
            val (mesgul, calistir) = rememberIs()
            Kart {
                KartBaslik("2. " + stringResource(R.string.kanalin)); Soluk(stringResource(R.string.kanalNeden)); Spacer(Modifier.size(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) { Girdi(q, { q = it }, Modifier.weight(1f), stringResource(R.string.kanalGirOrnek)); Spacer(Modifier.width(8.dp))
                    AnaButon(stringResource(R.string.bul), mesgul = mesgul) { calistir { try { bulunan = YT.kanalBul(q) } catch (e: Exception) { bildir(hataMetni(c, e)) } } } }
                bulunan?.let { k ->
                    Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) { Avatar(k.resim); Spacer(Modifier.width(12.dp)); Column { Text(k.ad, fontWeight = FontWeight.Bold); Soluk(Bicim.kisa(k.abone) + " " + stringResource(R.string.abone) + " · " + Bicim.tam(k.video) + " " + stringResource(R.string.video)) } }
                    AnaButon(stringResource(R.string.buBenim), Modifier.fillMaxWidth()) { kanalimYap(k); adim = 3 }
                }
            }
            IkinciButon(stringResource(R.string.simdilikAtla), Modifier.fillMaxWidth(), cizgili = true) { adim = 3 }
        }
        adim == 3 -> {
            var nis by remember { mutableStateOf(Ayar.nis) }
            Kart {
                KartBaslik("3. " + stringResource(R.string.hedefKitle))
                IcerikAyarlari()
                Etiket(stringResource(R.string.nisinNe)); Girdi(nis, { nis = it }, ipucu = "what if, scale comparison, space"); Soluk(stringResource(R.string.nisA), Modifier.padding(top = 6.dp))
                AnaButon(stringResource(R.string.devam), Modifier.fillMaxWidth().padding(top = 14.dp)) { Ayar.nis = nis.trim(); Ayar.bolge = Ayar.bolgeler.firstOrNull() ?: "US"; adim = 4 }
            }
        }
        else -> {
            AnahtarKarti("4. " + stringResource(R.string.aiAnahtari), stringResource(R.string.aiNeden), Ayar.aiAnahtar, ::aiDene, { Ayar.aiAnahtar = it }) { AiAdimlari() }
            AnaButon(stringResource(R.string.bitir), Modifier.fillMaxWidth().padding(top = 8.dp)) { g.sekme("panel") }
        }
    }
}

suspend fun apiDene(a: String) {
    val r = Ag.istek("GET", "https://www.googleapis.com/youtube/v3/channels?part=id&id=UCBR8-60-B28hp2BmDPdntcQ&key=" + Ag.k(a))
    if (r.durum != 200) throw YT.hataCoz(r.durum, r.metin); Kota.ekle(1)
}
suspend fun aiDene(a: String) {
    val eski = Ayar.aiAnahtar; Ayar.aiAnahtar = a
    try { Gemini.sor("Reply with the single word OK.", sicaklik = 0.0) } catch (e: Exception) { Ayar.aiAnahtar = eski; throw e }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ApiAdimlari() {
    Adim(1, stringResource(R.string.api1)) { Link(L_DATA, "YouTube Data API v3") }
    Adim(2, stringResource(R.string.api2)); Adim(3, stringResource(R.string.api3)) { Link(L_KIMLIK, stringResource(R.string.kimlikBilgileri)) }; Adim(4, stringResource(R.string.api4))
    Bilgi(stringResource(R.string.apiUcretsiz))
}

@Composable
private fun AiAdimlari() { Adim(1, stringResource(R.string.ai1)) { Link(L_AI, "Google AI Studio") }; Adim(2, stringResource(R.string.ai2)); Adim(3, stringResource(R.string.ai3)) }

@Composable
private fun AnahtarKarti(baslik: String, neden: String, mevcut: String, dene: suspend (String) -> Unit, kaydet: (String) -> Unit, adimlar: @Composable () -> Unit) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    var d by remember { mutableStateOf(mevcut) }
    var hata by remember { mutableStateOf<String?>(null) }
    val (mesgul, calistir) = rememberIs()
    Kart {
        KartBaslik(baslik); Soluk(neden); Spacer(Modifier.size(8.dp)); adimlar()
        Girdi(d, { d = it.replace(Regex("\\s"), "") }, ipucu = "AIza…")
        AnaButon(stringResource(R.string.kaydetDene), Modifier.fillMaxWidth().padding(top = 12.dp), mesgul = mesgul) {
            if (d.isBlank()) return@AnaButon
            calistir { hata = null; try { dene(d); kaydet(d); bildir(c.getString(R.string.anahtarCalisiyor)) } catch (e: Exception) { hata = hataMetni(c, e) } }
        }
        hata?.let { Box(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).background(Renk.kirmizi.copy(.1f)).padding(12.dp)) { Text(it, fontSize = 14.sp) } }
    }
}

@Composable
private fun IcerikAyarlari() {
    Ayar.surum
    Etiket(stringResource(R.string.icerikDili))
    val diller = listOf("en" to "English", "tr" to "Türkçe", "de" to "Deutsch", "es" to "Español", "fr" to "Français", "ru" to "Русский", "pt" to "Português")
    CipSatiri(diller, diller.firstOrNull { it.first == Ayar.icerikDili }, { it.second }) { Ayar.icerikDili = it.first }
    Etiket(stringResource(R.string.hedefBolgeler))
    val adlar = BOLGELER.filter { it != "GLOBAL" }.associateWith { bolgeAdiDuz(it) }
    Etiketler(adlar.values.toList(), Ayar.bolgeler.mapNotNull { adlar[it] }.toSet()) { ad -> val k = adlar.entries.first { it.value == ad }.key; val b = Ayar.bolgeler.toMutableSet(); if (k in b) b.remove(k) else b.add(k); if (b.isEmpty()) b.add("US"); Ayar.bolgeler = b.toList() }
}

/* ---------- Ayarlar ---------- */
@Composable
fun AyarlarEkrani() {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    Ayar.surum
    var sayfa by remember { mutableStateOf<String?>(null) }
    var kanalSor by remember { mutableStateOf(false) }
    var sifirla by remember { mutableStateOf(false) }
    val gizle = { a: String -> if (a.isBlank()) "—" else a.take(6) + "••••••" + a.takeLast(4) }
    @Composable fun Satir(baslik: String, alt: String, dugme: String, tikla: () -> Unit) = Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(baslik, fontWeight = FontWeight.SemiBold); Soluk(alt) }; IkinciButon(dugme, kucuk = true, tikla = tikla)
    }
    Kart {
        KartBaslik(stringResource(R.string.hesaplar))
        Satir(stringResource(R.string.googleHesabi), stringResource(if (Ayar.googleBagli) R.string.bagli else R.string.bagliDegil), stringResource(if (Ayar.googleBagli) R.string.yonet else R.string.bagla)) { g.git("googleBagla") }
        Satir(stringResource(R.string.aiAnahtari), gizle(Ayar.aiAnahtar), stringResource(if (Ayar.aiAnahtar.isBlank()) R.string.ekle else R.string.degistir)) { sayfa = "ai" }
        Satir(stringResource(R.string.kanalin), Ayar.kanalAd.ifBlank { "—" }, stringResource(R.string.degistir)) { kanalSor = true }
        Satir(stringResource(R.string.apiAnahtari) + " (" + stringResource(R.string.istegeBagli) + ")", gizle(Ayar.anahtar), stringResource(R.string.degistir)) { sayfa = "api" }
    }
    Kart {
        KartBaslik(stringResource(R.string.icerik)); IcerikAyarlari()
        var nis by remember { mutableStateOf(Ayar.nis) }
        Etiket(stringResource(R.string.nisinNe))
        Row(verticalAlignment = Alignment.CenterVertically) { Girdi(nis, { nis = it }, Modifier.weight(1f)); Spacer(Modifier.width(8.dp)); IkinciButon(stringResource(R.string.kaydet)) { Ayar.nis = nis.trim(); bildir(c.getString(R.string.kaydedildi)) } }
    }
    Kart {
        KartBaslik(stringResource(R.string.gorunum))
        Etiket(stringResource(R.string.tema))
        val temalar = listOf("koyu" to "🌙 " + stringResource(R.string.koyu), "acik" to "☀️ " + stringResource(R.string.acik), "amoled" to "⚫ " + stringResource(R.string.amoled), "sistem" to "📱 " + stringResource(R.string.sistem))
        CipSatiri(temalar, temalar.firstOrNull { it.first == Ayar.tema }, { it.second }) { Ayar.tema = it.first }
        Etiket(stringResource(R.string.arayuzDili))
        CipSatiri(Dil.DILLER, Dil.DILLER.firstOrNull { it.first == Dil.kod() }, { it.second }) { Dil.ayarla(it.first) }
    }
    Kart {
        KartBaslik(stringResource(R.string.bildirimler))
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(stringResource(R.string.rakipUyari), fontWeight = FontWeight.SemiBold); Soluk(stringResource(R.string.rakipUyariA)) }
            Cip(stringResource(if (Ayar.uyari) R.string.acik2 else R.string.kapali), Ayar.uyari) { Ayar.uyari = !Ayar.uyari; if (Ayar.uyari) Telefon.bildirimIzni() }
        }
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            IkinciButon(stringResource(R.string.bildirimIzni), Modifier.fillMaxWidth().padding(top = 6.dp), Icons.Rounded.Notifications) { Telefon.bildirimIzni() }
        IkinciButon(stringResource(R.string.simdiKontrol), Modifier.fillMaxWidth().padding(top = 8.dp), cizgili = true) { Bekci.simdi(c); bildir(c.getString(R.string.kontrolBasladi)) }
    }
    Kart {
        KartBaslik(stringResource(R.string.veri))
        Text(stringResource(R.string.kotaBugun), fontWeight = FontWeight.SemiBold); Soluk(Bicim.tam(Kota.kullanilan()) + " / 10.000 · " + stringResource(R.string.kotaSifir))
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            IkinciButon(stringResource(R.string.onbellekTemizle), kucuk = true) { Onbellek.temizle(); bildir(c.getString(R.string.temizlendi)) }
            IkinciButon(stringResource(R.string.tanitimGoster), kucuk = true) { Ayar.tanitimGoruldu = false }
            IkinciButon(stringResource(R.string.kurulum), kucuk = true) { g.git("kurulum") }
            IkinciButon(stringResource(R.string.sifirla), kucuk = true, renk = Renk.kirmizi) { sifirla = true }
        }
    }
    YardimKarti()
    Kart {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.uyg_ad), fontWeight = FontWeight.Bold); Soluk(stringResource(R.string.surum) + " " + BuildConfig.VERSION_NAME + " · matali")
            Soluk(stringResource(R.string.gizlilikNotu), Modifier.padding(top = 6.dp), hiza = TextAlign.Center)
        }
    }
    when (sayfa) {
        "ai" -> AltSayfa({ sayfa = null }) { AnahtarKarti(stringResource(R.string.aiAnahtari), stringResource(R.string.aiNeden), Ayar.aiAnahtar, ::aiDene, { Ayar.aiAnahtar = it; sayfa = null }) { AiAdimlari() } }
        "api" -> AltSayfa({ sayfa = null }) { AnahtarKarti(stringResource(R.string.apiAnahtari), stringResource(R.string.apiNeden), Ayar.anahtar, ::apiDene, { Ayar.anahtar = it; sayfa = null }) { ApiAdimlari() } }
    }
    if (kanalSor) AltSayfa({ kanalSor = false }) {
        var q by remember { mutableStateOf("") }
        val (mesgul, calistir) = rememberIs()
        Text(stringResource(R.string.kanalin), fontWeight = FontWeight.Bold, fontSize = 18.sp); Spacer(Modifier.size(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) { Girdi(q, { q = it }, Modifier.weight(1f), stringResource(R.string.kanalGirOrnek)); Spacer(Modifier.width(8.dp))
            AnaButon(stringResource(R.string.bul), mesgul = mesgul) { calistir { try { val k = YT.kanalBul(q); kanalimYap(k); bildir(c.getString(R.string.kanalBulundu, k.ad)); kanalSor = false } catch (e: Exception) { bildir(hataMetni(c, e)) } } } }
    }
    if (sifirla) AlertDialog({ sifirla = false }, text = { Text(stringResource(R.string.sifirlaSor)) },
        confirmButton = { TextButton({ c.getSharedPreferences("kanal", 0).edit().clear().commit(); Onbellek.temizle(); Yetki.unut(); sifirla = false; Ayar.koy("tanitimGoruldu", "0") }) { Text(stringResource(R.string.sifirla), color = Renk.kirmizi) } },
        dismissButton = { TextButton({ sifirla = false }) { Text(stringResource(R.string.y_vazgec)) } })
}

/* ---------- Tanıtım ---------- */
/** Tanıtım görseli: parlayan zemin, yükselen çubuklar ve ok (kod ile çizilir) */
@Composable
private fun TanitimGorsel(simge: androidx.compose.ui.graphics.vector.ImageVector, ilk: Boolean) {
    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            drawCircle(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Color(0xFF8B5CF6).copy(alpha = .45f), Color.Transparent)), size.minDimension / 2)
            if (ilk) {
                val w = size.width; val h = size.height
                listOf(.18f, .30f, .44f, .60f).forEachIndexed { i, y ->
                    val x = w * (.58f + i * .09f)
                    drawRoundRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFB04DF5), Color(0xFF5B3CC4))), androidx.compose.ui.geometry.Offset(x, h * (.78f - y)),
                        androidx.compose.ui.geometry.Size(w * .065f, h * y), androidx.compose.ui.geometry.CornerRadius(8f))
                }
                val p = androidx.compose.ui.graphics.Path().apply { moveTo(w * .12f, h * .72f); lineTo(w * .40f, h * .52f); lineTo(w * .55f, h * .58f); lineTo(w * .90f, h * .16f) }
                drawPath(p, Color(0xFFE546C8), style = androidx.compose.ui.graphics.drawscope.Stroke(9f, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                val u = androidx.compose.ui.graphics.Path().apply { moveTo(w * .93f, h * .10f); lineTo(w * .79f, h * .14f); lineTo(w * .89f, h * .25f); close() }
                drawPath(u, Color(0xFFE546C8))
            }
        }
        Box(Modifier.size(if (ilk) 108.dp else 120.dp).offset(x = if (ilk) (-28).dp else 0.dp).clip(RoundedCornerShape(32.dp)).background(Renk.gradyan), contentAlignment = Alignment.Center) {
            Icon(simge, null, tint = Color.White, modifier = Modifier.size(62.dp))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Tanitim(bitti: () -> Unit) {
    val s = listOf(Triple(Icons.Rounded.PlayArrow, R.string.tn1, R.string.tn1A), Triple(Icons.Rounded.Devices, R.string.tn6, R.string.tn6A), Triple(Icons.Rounded.Search, R.string.tn2, R.string.tn2A), Triple(Icons.Rounded.AutoAwesome, R.string.tn3, R.string.tn3A),
        Triple(Icons.Rounded.Tune, R.string.tn4, R.string.tn4A), Triple(Icons.Rounded.Lock, R.string.tn5, R.string.tn5A))
    val p = rememberPagerState { s.size }; val k = rememberCoroutineScope(); val e = LocalEk.current
    Column(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF1B1238), e.zemin, e.zemin))).statusBarsPadding().navigationBarsPadding().padding(22.dp)) {
        HorizontalPager(p, Modifier.weight(1f)) { i ->
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                TanitimGorsel(s[i].first, i == 0)
                Spacer(Modifier.size(18.dp))
                if (i == 0) Text(stringResource(R.string.uyg_ad), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    style = androidx.compose.ui.text.TextStyle(brush = androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color.White, Color(0xFFD9B8FF), Color(0xFFE546C8)))))
                Text(stringResource(s[i].second), fontSize = if (i == 0) 20.sp else 25.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Spacer(Modifier.size(10.dp))
                Text(stringResource(s[i].third), fontSize = 16.sp, color = e.soluk, textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            IkinciButon(stringResource(R.string.atla), Modifier.weight(1f), tikla = bitti)
            Row(Modifier.padding(horizontal = 10.dp)) {
                s.indices.forEach { i -> Box(Modifier.padding(3.dp).height(8.dp).width(if (i == p.currentPage) 20.dp else 8.dp).clip(RoundedCornerShape(50)).background(if (i == p.currentPage) Renk.vurgu else e.cizgi)) }
            }
            AnaButon(stringResource(if (p.currentPage == s.size - 1) R.string.basla else R.string.ileri), Modifier.weight(1f), Icons.AutoMirrored.Rounded.ArrowForward) {
                if (p.currentPage < s.size - 1) k.launch { p.animateScrollToPage(p.currentPage + 1) } else bitti()
            }
        }
    }
}
