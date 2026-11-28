package com.benim.kanalkocu.ui.ekran

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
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
import com.benim.kanalkocu.veri.*
import kotlinx.coroutines.async
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Locale

/* ---------- Ortak ---------- */

/** Yapay zekâ anahtarı yoksa uyarı kartı gösterir ve false döner */
@Composable
fun aiVarMi(): Boolean {
    val g = LocalGezgin.current
    if (Ayar.aiAnahtar.isNotBlank()) return true
    Kart { BosDurum(Icons.Rounded.AutoAwesome, stringResource(R.string.aiGerekli), stringResource(R.string.aiGerekliA)) { AnaButon(stringResource(R.string.aiAnahtarEkle)) { g.git("ayarlar") } } }
    return false
}

@Composable
fun Calisiyor(metin: String) = Kart { Row(verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 3.dp); Spacer(Modifier.width(10.dp)); Soluk(metin) } }

private fun JSONArray?.yazi(): List<String> = metinler().map { it.trim() }.filter { it.isNotBlank() }
private fun bugun() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(System.currentTimeMillis())
fun etiketDuzelt(l: List<String>) = l.map { "#" + it.trim().removePrefix("#").replace(" ", "") }.filter { it.length > 1 }.distinct()

/** Platformun uygulamasında açar (yoksa tarayıcı) */
fun profilAc(c: Context, platform: String, kullanici: String) {
    val k = kullanici.trim().removePrefix("@")
    disariAc(c, if (platform == Hesaplar.IG) "https://www.instagram.com/$k/" else if (platform == Hesaplar.TT) "https://www.tiktok.com/@$k" else "https://www.youtube.com/@$k")
}

/** Videoyu Instagram / TikTok uygulamasına gönderir; açıklamayı panoya kopyalar */
fun uygulamayaGonder(c: Context, platform: String, uri: Uri, mime: String, metin: String): Boolean {
    kopyala(c, metin)
    val i = Intent(Intent.ACTION_SEND).setType(mime.ifBlank { "video/*" }).putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    val paketler = if (platform == Hesaplar.IG) listOf("com.instagram.android") else listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
    for (p in paketler) try { c.startActivity(Intent(i).setPackage(p)); return true } catch (_: Exception) {}
    return try { c.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true } catch (_: Exception) { false }
}

/* ---------- Bağlantı ekranı (Instagram / TikTok) ---------- */
@Composable
fun SosyalBaglaEkrani(platform: String, grup0: String, mevcut: Boolean) {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    val aktif = Hesaplar.aktif()
    var grup by remember { mutableStateOf(if (mevcut) aktif?.grupAdi ?: grup0 else grup0) }
    var jeton by remember { mutableStateOf("") }
    var kullanici by remember { mutableStateOf("") }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    val (mesgul, is_) = rememberIs()
    val e = LocalEk.current

    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        PlatformRozeti(platform, 44.dp); Spacer(Modifier.width(12.dp))
        Column { Text(platformAdi(platform), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp); Soluk(stringResource(if (platform == Hesaplar.IG) R.string.igBaglaA else R.string.ttBaglaA)) }
    }
    if (platform == Hesaplar.IG) {
        Kart {
            KartBaslik(stringResource(R.string.verileriBagla), Icons.Rounded.Insights)
            Adim(1, stringResource(R.string.igAdim1))
            Adim(2, stringResource(R.string.igAdim2)) { IkinciButon("developers.facebook.com", kucuk = true, cizgili = true, simge = Icons.AutoMirrored.Rounded.OpenInNew) { disariAc(c, "https://developers.facebook.com/apps/") } }
            Adim(3, stringResource(R.string.igAdim3))
            Adim(4, stringResource(R.string.igAdim4))
            Girdi(jeton, { jeton = it }, ipucu = "IGAA…")
            Spacer(Modifier.height(10.dp))
            AnaButon(stringResource(R.string.bagla), Modifier.fillMaxWidth(), Icons.Rounded.Link, mesgul = mesgul) {
                if (jeton.isBlank()) return@AnaButon
                hata = null
                is_ { try {
                    val eski = if (mevcut) aktif else null
                    val h = Hesaplar.instagramEkle(jeton, grup.ifBlank { "Instagram" })
                    if (eski != null && eski.platform == Hesaplar.IG && eski.id != h.id && !Instagram.bagliHesap(eski.id)) Hesaplar.sil(eski.id)
                    Hesaplar.gec(h.id); bildir(c.getString(R.string.hesapBaglandi)); g.sekme("panel")
                } catch (x: Exception) { hata = x } }
            }
            Soluk(stringResource(R.string.jetonYerel), Modifier.padding(top = 6.dp))
        }
    } else {
        Kart {
            KartBaslik(stringResource(R.string.verileriBagla), Icons.Rounded.Insights)
            Adim(1, stringResource(R.string.ttAdim1)) { IkinciButon("developers.tiktok.com", kucuk = true, cizgili = true, simge = Icons.AutoMirrored.Rounded.OpenInNew) { disariAc(c, "https://developers.tiktok.com/apps/") } }
            Adim(2, stringResource(R.string.ttAdim2))
            Adim(3, stringResource(R.string.ttAdim3)) {
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(e.kart2).clickable { kopyala(c, TikTok.YONLENDIR); bildir(c.getString(R.string.kopyalandi)) }.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(TikTok.YONLENDIR, Modifier.weight(1f), fontSize = 12.5.sp); Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp))
                }
            }
            Adim(4, stringResource(R.string.ttAdim4))
            var ist by remember { mutableStateOf(TikTok.istemci) }
            var giz by remember { mutableStateOf(TikTok.gizli) }
            Etiket("Client key"); Girdi(ist, { ist = it }, ipucu = "aw…")
            Etiket("Client secret"); Girdi(giz, { giz = it }, ipucu = "••••")
            Spacer(Modifier.height(10.dp))
            AnaButon(stringResource(R.string.tiktokIleGiris), Modifier.fillMaxWidth(), Icons.AutoMirrored.Rounded.Login) {
                if (ist.isBlank() || giz.isBlank()) { bildir(c.getString(R.string.h_ttAnahtarYok)); return@AnaButon }
                TikTok.istemci = ist; TikTok.gizli = giz
                val durum = java.util.UUID.randomUUID().toString().take(12)
                Ayar.nesneKoy("ttDurum", JSONObject().put("d", durum).put("g", grup.ifBlank { "TikTok" }).put("m", if (mevcut) aktif?.id ?: "" else ""))
                disariAc(c, TikTok.girisAdresi(durum))
            }
            Soluk(stringResource(R.string.ttSayfaNot), Modifier.padding(top = 6.dp))
        }
    }
    hata?.let { Bilgi("⚠️ " + hataMetni(c, it)) }
    if (!mevcut) {
        Kart {
            KartBaslik(stringResource(R.string.baglamadanEkle), Icons.Rounded.AutoAwesome)
            Soluk(stringResource(R.string.baglamadanEkleA))
            Spacer(Modifier.height(8.dp))
            Girdi(kullanici, { kullanici = it }, ipucu = "@kullanici")
            Spacer(Modifier.height(8.dp))
            IkinciButon(stringResource(R.string.ekle), Modifier.fillMaxWidth(), Icons.Rounded.Add) {
                if (kullanici.isBlank()) return@IkinciButon
                Hesaplar.elleEkle(platform, kullanici, grup.ifBlank { kullanici.removePrefix("@") }); g.sekme("panel")
            }
        }
        Kart { GrupSecici(grup) { grup = it } }
    }
}

/** TikTok girişinden dönen kodu işler (Gezinme çağırır) */
suspend fun tiktokDonusu(c: Context, kod: String, durum: String, hata: String): String {
    val d = Ayar.nesne("ttDurum") ?: JSONObject()
    if (hata.isNotBlank()) return c.getString(R.string.g_iptal)
    if (kod.isBlank() || d.optString("d") != durum) return c.getString(R.string.ttDurumHata)
    return try {
        val m = d.optString("m")
        val h = Hesaplar.tiktokEkle(kod, d.optString("g", "TikTok"))
        if (m.isNotBlank() && m != h.id && Hesaplar.liste().any { it.id == m && it.platform == Hesaplar.TT }) Hesaplar.sil(m)
        Hesaplar.gec(h.id)
        Ayar.nesneKoy("ttDurum", null)
        c.getString(R.string.hesapBaglandi)
    } catch (e: Exception) { hataMetni(c, e) }
}

/* ---------- Instagram / TikTok paneli ---------- */
@Composable
fun SosyalPanel() {
    val c = LocalContext.current; val g = LocalGezgin.current
    Ayar.surum
    val h = Hesaplar.aktif() ?: return
    val p = h.platform
    if (!Sosyal.bagli()) {
        Kart {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HesapAvatar(h, 56.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) { Text(h.ad, fontWeight = FontWeight.Bold, fontSize = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis); Soluk(platformAdi(p) + " · @" + h.kullanici.removePrefix("@")) }
                SimgeButon(Icons.AutoMirrored.Rounded.OpenInNew) { profilAc(c, p, h.kullanici) }
            }
            Spacer(Modifier.height(10.dp))
            Bilgi(stringResource(R.string.sosyalBagliDegilA))
            Spacer(Modifier.height(6.dp))
            IkinciButon(stringResource(R.string.verileriBagla), Modifier.fillMaxWidth(), Icons.Rounded.Insights) { g.git("sosyalBagla/$p?m=1") }
        }
        AnaButon(stringResource(R.string.videoPaylasHazirla), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.Rounded.Upload) { g.git("paylas") }
        SosyalPlan(p, null)
        ParaKarti(p, null, null)
        return
    }
    Yukle(h.id, iskelet = { Iskelet(150.dp); Iskelet(90.dp, 4) }, yukle = {
        kotlinx.coroutines.coroutineScope {
            val pr = async { Sosyal.profil() }
            val ic = async { try { Sosyal.icerikler() } catch (_: Exception) { emptyList() } }
            val prf = pr.await()
            Hesaplar.profildenGuncelle(prf)
            YT.anlikEkle(prf.takipci, prf.begeni, prf.gonderi)
            prf to ic.await()
        }
    }) { (prf, l), _ ->
        val an = YT.anliklar()
        val gun = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val f7 = an.firstOrNull { it.g >= gun.format(System.currentTimeMillis() - 7 * 864e5.toLong()) && it.g < gun.format(System.currentTimeMillis()) }
        val med = l.filter { it.saat > 48 }.map { it.izl }.sorted().let { if (it.isEmpty()) 0L else it[it.size / 2] }
        ProfilKarti(h, prf.ad.ifBlank { h.ad }, "@" + prf.kullanici, an.takeLast(30).map { it.a.toDouble() }, { profilAc(c, p, prf.kullanici) }) {
            IstatIzgara(
                { m -> Istat(Bicim.kisa(prf.takipci), stringResource(R.string.takipci), m, simge = Icons.Rounded.Groups, simgeRenk = Renk.vurgu) { f7?.let { val d = prf.takipci - it.a; Text((if (d >= 0) "+" else "") + Bicim.kisa(d) + " · 7" + stringResource(R.string.gunKisa), color = if (d >= 0) Renk.yesil else Renk.kirmizi, fontSize = 12.sp, fontWeight = FontWeight.Bold) } } },
                { m -> if (p == Hesaplar.TT) Istat(Bicim.kisa(prf.begeni), stringResource(R.string.toplamBegeni), m, simge = Icons.Rounded.Favorite, simgeRenk = Renk.pembe) else Istat(Bicim.kisa(prf.takip), stringResource(R.string.takipEdilen), m, simge = Icons.Rounded.PersonAdd, simgeRenk = Renk.pembe) },
                { m -> Istat(Bicim.tam(prf.gonderi), stringResource(if (p == Hesaplar.TT) R.string.video else R.string.gonderi), m, simge = Icons.Rounded.VideoLibrary, simgeRenk = Renk.kirmizi) },
                { m -> Istat(Bicim.kisa(med), stringResource(R.string.ortalamaIzlenme), m, simge = Icons.Rounded.Visibility, simgeRenk = Renk.mavi) }
            )
        }
        AnaButon(stringResource(R.string.videoPaylasHazirla), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.Rounded.Upload) { g.git("paylas") }
        SosyalPlan(p, l)
        ParaKarti(p, prf, l)
        Kart {
            KartBaslik(stringResource(R.string.buyume), Icons.AutoMirrored.Rounded.TrendingUp)
            if (an.size >= 2) { val son = an.takeLast(60); Soluk(stringResource(R.string.takipciGrafik)); CizgiGrafik(son.map { it.a.toDouble() }, sol = son.first().g.drop(5), sag = son.last().g.drop(5)) }
            else Soluk(stringResource(R.string.buyumeBekle))
        }
        BolumBaslik(stringResource(R.string.sonIcerikler)) { Soluk(stringResource(R.string.katAciklama)) }
        Kart { if (l.isEmpty()) BosDurum(Icons.Rounded.VideoLibrary, stringResource(R.string.videoYok)) else l.forEach { IcerikSatiri(it) } }
    }
}

/** Kanal/profil başlık kartı: hesap resmi, ad, mini eğilim çizgisi ve istatistikler */
@Composable
fun ProfilKarti(h: Hesap?, ad: String, alt: String, egilim: List<Double>, tikla: () -> Unit, icerik: @Composable ColumnScope.() -> Unit) {
    val e = LocalEk.current
    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(22.dp)).background(e.kart).border(1.dp, e.cizgi, RoundedCornerShape(22.dp))
    ) {
        Box(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Renk.vurgu.copy(alpha = .30f), Color.Transparent))).clickable(onClick = tikla).padding(16.dp)) {
            MiniGrafik(egilim, Modifier.align(Alignment.TopEnd).fillMaxWidth(.55f).height(64.dp), Renk.pembe)
            Row(verticalAlignment = Alignment.CenterVertically) {
                HesapAvatar(h, 60.dp); Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(ad, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Soluk(alt, maxSatir = 1)
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = e.soluk)
            }
        }
        Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), content = icerik)
    }
}

@Composable
private fun PlanSatiri(simge: androidx.compose.ui.graphics.vector.ImageVector, renk: Color, metin: String, alt: String = "", tikla: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().let { if (tikla != null) it.clickable(onClick = tikla) else it }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(renk.copy(alpha = .16f)), contentAlignment = Alignment.Center) { Icon(simge, null, tint = renk, modifier = Modifier.size(18.dp)) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) { Text(metin, fontSize = 14.sp, fontWeight = FontWeight.Medium); if (alt.isNotBlank()) Soluk(alt, maxSatir = 1) }
        if (tikla != null) Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = LocalEk.current.soluk)
    }
}

@Composable
private fun SosyalPlan(p: String, l: List<Icerik>?) {
    val c = LocalContext.current; val g = LocalGezgin.current
    Kart {
        KartBaslik(stringResource(R.string.bugunPlan), Icons.Rounded.CalendarMonth)
        enIyiSaatHesapla(c)?.let { (s, k) -> PlanSatiri(Icons.Rounded.Schedule, Renk.mavi, stringResource(R.string.bugunSaat, Bicim.saat(s.oneri)), k) { g.git("saat") } }
        l?.firstOrNull()?.let { v ->
            PlanSatiri(Icons.Rounded.EmojiEvents, Renk.sari, when { v.kat >= 1.5 -> stringResource(R.string.sonVideoIyi, "%.1f".format(v.kat)); v.kat < .7 -> stringResource(R.string.sonVideoZayif); else -> stringResource(R.string.sonVideoNormal) }, v.baslik)
            val gn = (v.saat / 24).toInt(); if (gn > 1) PlanSatiri(Icons.Rounded.NotificationsActive, Renk.turuncu, stringResource(R.string.yuklemeHatirlat, gn.toString()))
        }
        PlanSatiri(Icons.Rounded.Whatshot, Renk.kirmizi, stringResource(R.string.trendlereBak), Istem2.platformAdi(p)) { g.git("trend") }
        PlanSatiri(Icons.Rounded.Tag, Renk.vurgu, stringResource(R.string.hashtagArastir)) { g.sekme("kelime") }
    }
}

/** Para kazanma şartları (TikTok Creator Rewards) / Instagram takipçi hedefi */
@Composable
private fun ParaKarti(p: String, prf: Profil?, l: List<Icerik>?) {
    Kart {
        KartBaslik(stringResource(R.string.paraKazanma), Icons.Rounded.Star, Renk.sari)
        if (p == Hesaplar.TT) {
            val tk = prf?.takipci ?: 0
            val izl30 = l?.filter { it.saat <= 24 * 30 }?.sumOf { it.izl }
            Row { Text(stringResource(R.string.takipci), Modifier.weight(1f), fontSize = 13.sp); Text(Bicim.tam(tk) + " / 10.000", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            Cubuk(tk / 10_000.0, Modifier.padding(vertical = 6.dp))
            Row { Text(stringResource(R.string.izl30gun), Modifier.weight(1f), fontSize = 13.sp); Text((izl30?.let { Bicim.kisa(it) } ?: "—") + " / 100K", fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            Cubuk((izl30 ?: 0) / 100_000.0, Modifier.padding(vertical = 6.dp))
            Soluk(stringResource(R.string.ttOdulNot))
        } else {
            val tk = prf?.takipci ?: 0; val hd = Ayar.hedefAbone.coerceAtLeast(100)
            Row { Text(stringResource(R.string.hedef) + ": " + Bicim.tam(hd) + " " + stringResource(R.string.takipci), Modifier.weight(1f), fontSize = 13.sp); Text(Bicim.tam(tk), fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            Cubuk(tk.toDouble() / hd, Modifier.padding(vertical = 6.dp))
            Soluk(stringResource(R.string.igParaNot))
        }
    }
}

@Composable
fun IcerikSatiri(v: Icerik) {
    val c = LocalContext.current
    Row(Modifier.fillMaxWidth().clickable { if (v.link.isNotBlank()) disariAc(c, v.link) }.padding(vertical = 8.dp)) {
        Box(Modifier.width(64.dp).height(96.dp).clip(RoundedCornerShape(10.dp)).background(LocalEk.current.kart2)) {
            if (v.resim.isNotBlank()) AsyncImage(v.resim, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(v.baslik.ifBlank { "—" }, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Soluk(Bicim.kisa(v.izl) + " " + stringResource(R.string.izlenme) + " · " + Bicim.goreli(v.zaman), maxSatir = 1)
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                KatRozeti(v.kat)
                Rozet("♥ " + Bicim.kisa(v.beg)); Rozet("💬 " + Bicim.kisa(v.yor))
                if (v.pay > 0) Rozet("↗ " + Bicim.kisa(v.pay))
                if (v.kayit > 0) Rozet("🔖 " + Bicim.kisa(v.kayit))
            }
        }
    }
}

/* ---------- Hashtag araştırması (Instagram / TikTok "Kelime" sekmesi) ---------- */
@Composable
fun HashtagEkrani() {
    val c = LocalContext.current; val bildir = LocalBildir.current
    val p = Hesaplar.platform
    if (!aiVarMi()) return
    var konu by remember { mutableStateOf(Ayar.s("htKonu", Ayar.nisMetni())) }
    var sonuc by remember { mutableStateOf(Ayar.nesne("htSonuc")) }
    var secili by remember { mutableStateOf(setOf<String>()) }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    val (mesgul, is_) = rememberIs()
    val sinir = if (p == Hesaplar.IG) 5 else 6
    val ara = {
        if (konu.isNotBlank()) { hata = null; is_ { try {
            Ayar.koy("htKonu", konu)
            val r = Gemini.json(Gemini.istem(Istem2.hashtag, Istem2.platformAdi(p), konu, bolgeAdiMetin(c, Ayar.bolge), Ayar.icerikDili, Istem2.kurallar(p)), .6, ara = true)
            r.put("_k", konu).put("_p", p); Ayar.nesneKoy("htSonuc", r); sonuc = r
            secili = etiketDuzelt(r.optJSONArray("set").yazi()).take(sinir).toSet()
        } catch (e: Exception) { hata = e } } }
    }
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Girdi(konu, { konu = it }, Modifier.weight(1f), stringResource(R.string.hashtagKonu), ara = ara)
            Spacer(Modifier.width(8.dp)); AnaButon("", simge = Icons.Rounded.Search, mesgul = mesgul, tikla = ara)
        }
        val bAd = BOLGELER.associateWith { bolgeAdiMetin(c, it) }
        CipSatiri(BOLGELER, Ayar.bolge, { bAd[it] ?: it }) { Ayar.bolge = it }
    }
    Bilgi(stringResource(if (p == Hesaplar.IG) R.string.igHashtagBilgi else R.string.ttHashtagBilgi))
    if (mesgul) Calisiyor(stringResource(R.string.webdeAraniyor))
    hata?.let { HataKutusu(it) { ara() } }
    val r = sonuc ?: return
    if (secili.isEmpty()) secili = etiketDuzelt(r.optJSONArray("set").yazi()).take(sinir).toSet()
    Kart {
        KartBaslik(stringResource(R.string.hazirSet) + " (${secili.size}/$sinir)", Icons.Rounded.Tag) {
            SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, secili.joinToString(" ")); bildir(c.getString(R.string.kopyalandi)) }
        }
        Etiketler(secili.toList(), secili) { secili = secili - it }
        Soluk(stringResource(R.string.etiketDokun), Modifier.padding(top = 6.dp))
    }
    r.optJSONArray("gruplar").nesneler().forEach { gr ->
        Kart {
            val ad = gr.optString("ad")
            KartBaslik(when (ad) { "broad" -> stringResource(R.string.htGenis); "mid" -> stringResource(R.string.htOrta); "niche" -> stringResource(R.string.htNis); else -> "🔥 " + stringResource(R.string.htTrend) })
            gr.optJSONArray("etiketler").nesneler().forEach { t ->
                val et = etiketDuzelt(listOf(t.optString("e"))).firstOrNull() ?: return@forEach
                Row(Modifier.fillMaxWidth().clickable {
                    secili = if (et in secili) secili - et else if (secili.size < sinir) secili + et else { bildir(c.getString(R.string.etiketSiniri, sinir.toString())); secili }
                }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (et in secili) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline, null, tint = if (et in secili) Renk.vurgu else LocalEk.current.soluk, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) { Text(et, fontWeight = FontWeight.SemiBold); t.optString("not").takeIf { it.isNotBlank() }?.let { Soluk(it, maxSatir = 2) } }
                    Rozet(when (t.optString("pop")) { "high" -> stringResource(R.string.yuksek); "medium" -> stringResource(R.string.orta); else -> stringResource(R.string.dusuk) },
                        when (t.optString("pop")) { "high" -> RozetTur.YESIL; "medium" -> RozetTur.SARI; else -> RozetTur.NORMAL })
                }
            }
        }
    }
    r.optJSONArray("aramalar").yazi().takeIf { it.isNotEmpty() }?.let { l ->
        Kart { KartBaslik("🔎 " + stringResource(R.string.insanlarNeAriyor)); Etiketler(l) { kopyala(c, it); bildir(c.getString(R.string.kopyalandi)) } }
    }
    r.optString("ipucu").takeIf { it.isNotBlank() }?.let { Bilgi("💡 $it") }
    Soluk(stringResource(R.string.aiTahminNot), Modifier.padding(4.dp))
}

fun bolgeAdiMetin(c: Context, b: String) = if (b == "GLOBAL") c.getString(R.string.global) else Bicim.bayrak(b) + " " + Bicim.ulke(b)

/* ---------- Viral & trend (web aramalı, tüm platformlar) ---------- */
@Composable
fun TrendEkrani() {
    if (!aiVarMi()) return
    var p by remember { mutableStateOf(Hesaplar.platform) }
    CipSatiri(listOf("yt", "ig", "tt"), p, { Istem2.platformAdi(it) }) { p = it }
    TrendIcerik(p)
}

@Composable
fun TrendIcerik(p: String) {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    var tur by remember { mutableIntStateOf(0) }
    val anahtar = "trend_$p"
    Yukle(p, tur, iskelet = { Calisiyor(stringResource(R.string.trendAraniyor)); Iskelet(90.dp, 3) }, yukle = {
        val k = Ayar.nesne(anahtar)
        if (tur == 0 && k != null && System.currentTimeMillis() - k.optLong("_z") < 6 * 3_600_000L && k.optString("_b") == Ayar.bolge) return@Yukle k
        val r = Gemini.json(Gemini.istem(Istem2.trend, Istem2.platformAdi(p), Ayar.nisMetni().ifBlank { "general" }, bolgeAdiMetin(c, Ayar.bolge), bugun(), Ayar.icerikDili), .7, ara = true)
        r.put("_z", System.currentTimeMillis()).put("_b", Ayar.bolge); Ayar.nesneKoy(anahtar, r); r
    }) { r, _ ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Soluk(stringResource(R.string.webTrendA, Istem2.platformAdi(p)), Modifier.weight(1f))
            SimgeButon(Icons.Rounded.Refresh) { tur++ }
        }
        r.optJSONArray("trendler").nesneler().forEach { t ->
            Kart {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.optString("baslik"), fontWeight = FontWeight.Bold, fontSize = 15.5.sp, modifier = Modifier.weight(1f))
                    when (t.optString("durum")) {
                        "new" -> Rozet("✨ " + stringResource(R.string.yeniRozet), RozetTur.YESIL)
                        "peak" -> Rozet("🔥 " + stringResource(R.string.zirvede), RozetTur.ATES)
                        else -> Rozet("↘ " + stringResource(R.string.dususte), RozetTur.KIRMIZI)
                    }
                }
                Rozet(when (t.optString("tur")) { "sound" -> "🎵 " + stringResource(R.string.trSes); "format" -> "🎬 Format"; "challenge" -> "🏆 " + stringResource(R.string.trMeydan); else -> "💡 " + stringResource(R.string.trKonu) })
                Spacer(Modifier.height(6.dp))
                Text(t.optString("neden"), fontSize = 13.5.sp)
                t.optString("nasil").takeIf { it.isNotBlank() }?.let { Spacer(Modifier.height(6.dp)); Text("👉 $it", fontSize = 13.5.sp, color = Renk.vurgu) }
                t.optString("ornek").takeIf { it.isNotBlank() }?.let { o ->
                    Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(LocalEk.current.kart2).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("“$o”", Modifier.weight(1f), fontSize = 13.sp)
                        SimgeButon(Icons.Rounded.Book) { bildir(c.getString(if (Ayar.fikirEkle(o, t.optString("baslik"))) R.string.deftereEklendi else R.string.zatenDefterde)) }
                        Spacer(Modifier.width(6.dp))
                        SimgeButon(Icons.Rounded.Description) { g.git(Rota.senaryo(o)) }
                    }
                }
            }
        }
        r.optString("not").takeIf { it.isNotBlank() }?.let { Soluk("ℹ️ $it", Modifier.padding(4.dp)) }
    }
}

/* ---------- Instagram / TikTok fikirleri ---------- */
@Composable
fun SosyalFikirler() {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    val p = Hesaplar.platform
    if (!aiVarMi()) return
    var sekme by remember { mutableIntStateOf(0) }
    Sekmeler(listOf("✨ " + stringResource(R.string.gununFikirleri), "🔥 " + stringResource(R.string.trendler), "📒 " + stringResource(R.string.fikirDefteri)), sekme) { if (it == 2) g.git("defter") else sekme = it }
    if (sekme == 1) { TrendIcerik(p); return }
    var tur by remember { mutableIntStateOf(0) }
    Yukle(p, tur, iskelet = { Calisiyor(stringResource(R.string.fikirUretiliyor)); Iskelet(70.dp, 4) }, yukle = {
        val k = Ayar.nesne("sosyalFikir")
        if (tur == 0 && k != null && k.optString("g") == bugun()) return@Yukle k
        val r = Gemini.json(Gemini.istem(Istem2.fikir, Istem2.platformAdi(p), Ayar.nisMetni().ifBlank { Hesaplar.aktif()?.ad ?: "" }, Ayar.icerikDili, Istem2.kurallar(p)), 1.0, ara = true)
        r.put("g", bugun()); Ayar.nesneKoy("sosyalFikir", r); r
    }) { r, _ ->
        Kart {
            KartBaslik("✨ " + stringResource(R.string.gununFikirleri)) { SimgeButon(Icons.Rounded.Refresh) { tur++ } }
            Gemini.dizi(r, "fikirler", "ideas").nesneler().forEach { f ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(12.dp)).background(LocalEk.current.kart2).padding(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(f.optString("baslik"), fontWeight = FontWeight.Bold)
                        f.optString("kanca").takeIf { it.isNotBlank() }?.let { Text("🎣 $it", fontSize = 13.sp, color = Renk.vurgu, modifier = Modifier.padding(top = 3.dp)) }
                        f.optString("neden").takeIf { it.isNotBlank() }?.let { Soluk(it, Modifier.padding(top = 3.dp)) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SimgeButon(Icons.Rounded.Book) { bildir(c.getString(if (Ayar.fikirEkle(f.optString("baslik"), f.optString("kanca"))) R.string.deftereEklendi else R.string.zatenDefterde)) }
                        SimgeButon(Icons.Rounded.Description) { g.git(Rota.senaryo(f.optString("baslik"))) }
                    }
                }
            }
        }
    }
}

/* ---------- Instagram / TikTok takip listesi ("Rakipler") ---------- */
@Composable
fun SosyalRakipler() {
    val c = LocalContext.current
    val p = Hesaplar.platform
    var girdi by remember { mutableStateOf("") }
    var analiz by remember { mutableStateOf<Pair<String, JSONObject?>?>(null) }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    val (mesgul, is_) = rememberIs()
    val l = Ayar.metinListesi("sosyalRakipler")
    Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Girdi(girdi, { girdi = it }, Modifier.weight(1f), "@kullanici")
            Spacer(Modifier.width(8.dp))
            AnaButon("", simge = Icons.Rounded.Add) {
                val k = girdi.trim().substringAfterLast("/").substringBefore("?").removePrefix("@")
                if (k.isNotBlank() && k !in l) Ayar.metinListesiKoy("sosyalRakipler", listOf(k) + l); girdi = ""
            }
        }
        Soluk(stringResource(R.string.sosyalRakipA, platformAdi(p)), Modifier.padding(top = 6.dp))
    }
    if (l.isEmpty()) Kart { BosDurum(Icons.Rounded.Groups, stringResource(R.string.rakipYok), stringResource(R.string.sosyalRakipBos)) }
    else Kart {
        l.forEach { k ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                HesapAvatar(Hesap("", p, k), 40.dp); Spacer(Modifier.width(10.dp))
                Text("@$k", Modifier.weight(1f), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                SimgeButon(Icons.AutoMirrored.Rounded.OpenInNew) { profilAc(c, p, k) }
                Spacer(Modifier.width(6.dp))
                SimgeButon(Icons.Rounded.AutoAwesome, renk = Renk.vurgu) {
                    if (Ayar.aiAnahtar.isBlank()) return@SimgeButon
                    analiz = k to null; hata = null
                    is_ { try { analiz = k to Gemini.json(Gemini.istem(Istem2.rakip, platformAdi(p), k, Ayar.nisMetni()), .5, ara = true) } catch (e: Exception) { hata = e; analiz = null } }
                }
                Spacer(Modifier.width(6.dp))
                SimgeButon(Icons.Rounded.DeleteOutline) { Ayar.metinListesiKoy("sosyalRakipler", l - k) }
            }
        }
    }
    hata?.let { HataKutusu(it) }
    analiz?.let { (k, r) ->
        AltSayfa({ analiz = null }) {
            Text("@$k", fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
            if (r == null || mesgul) { Calisiyor(stringResource(R.string.webdeAraniyor)); return@AltSayfa }
            Text(r.optString("ozet"), Modifier.padding(vertical = 8.dp))
            listOf(R.string.rkGuclu to "guclu", R.string.rkFormat to "formatlar", R.string.rkUygula to "uygula", R.string.rkFark to "fark").forEach { (b, a) ->
                val x = r.optJSONArray(a).yazi(); if (x.isNotEmpty()) { Etiket(stringResource(b)); x.forEach { Text("• $it", fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) } }
            }
            if (r.optString("guven") == "low") Bilgi(stringResource(R.string.rkGuvenDusuk))
        }
    }
}

/* ---------- Instagram / TikTok için video paylaşımı hazırlama ---------- */
@Composable
fun PaylasEkrani(gelenUri: String, platform0: String) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    var is0 by remember { mutableStateOf(Ayar.nesne("paylasIsi")) }
    val kaydet = { o: JSONObject? -> Ayar.nesneKoy("paylasIsi", o); is0 = o }
    LaunchedEffect(gelenUri) {
        if (gelenUri.isNotBlank() && is0?.optString("uri") != gelenUri) kaydet(JSONObject().put("uri", gelenUri).put("mime", "video/*").put("p", platform0.ifBlank { Hesaplar.platform }))
    }
    val o = is0
    val p = (o?.optString("p")?.takeIf { it.isNotBlank() } ?: platform0.ifBlank { Hesaplar.platform }).let { if (it == "yt") Hesaplar.IG else it }
    val sonuc = o?.optJSONObject("sonuc")
    Adimlar(listOf(stringResource(R.string.adimSec), stringResource(R.string.adimAnaliz), stringResource(R.string.adimDuzenle), stringResource(R.string.adimPaylas)),
        when { o == null -> 0; sonuc == null -> 1; o.optBoolean("paylasildi") -> 3; else -> 2 })
    CipSatiri(listOf(Hesaplar.IG, Hesaplar.TT), p, { platformAdi(it) }) { kaydet((o ?: JSONObject()).put("p", it).also { j -> j.remove("sonuc") }) }
    if (!aiVarMi()) return
    val (mesgul, is_) = rememberIs()
    var yuzde by remember { mutableIntStateOf(-1) }
    var kucult by remember { mutableStateOf(false) }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    var konu by remember { mutableStateOf("") }

    if (o == null || o.optString("uri").isBlank()) {
        Kart {
            BosDurum(Icons.Rounded.VideoFile, stringResource(R.string.paylasBaslik), stringResource(R.string.paylasA, platformAdi(p)))
            AnaButon(stringResource(R.string.videoSec), Modifier.fillMaxWidth(), Icons.Rounded.VideoLibrary) {
                is_ { Telefon.videoSec()?.let { u -> kaydet(JSONObject().put("uri", u.toString()).put("mime", c.contentResolver.getType(u) ?: "video/mp4").put("p", p)) } }
            }
        }
        Kart {
            KartBaslik(stringResource(R.string.videosuzYaz), Icons.Rounded.EditNote)
            Girdi(konu, { konu = it }, ipucu = stringResource(R.string.videoNeAnlatiyor), satir = 3)
            Spacer(Modifier.height(8.dp))
            IkinciButon(stringResource(R.string.uret), Modifier.fillMaxWidth(), Icons.Rounded.AutoAwesome, mesgul = mesgul) {
                if (konu.isBlank()) return@IkinciButon
                hata = null; is_ { try {
                    val r = Gemini.json(Gemini.istem(Istem2.metin, Istem2.platformAdi(p), Ayar.nisMetni(), Ayar.icerikDili, Istem2.kurallar(p), konu), .8)
                    kaydet(JSONObject().put("uri", "").put("p", p).put("sonuc", r))
                } catch (e: Exception) { hata = e } }
            }
        }
        hata?.let { HataKutusu(it) }
        return
    }
    if (sonuc == null) {
        Kart {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Movie, null, tint = Renk.vurgu); Spacer(Modifier.width(10.dp))
                Text(Uri.parse(o.optString("uri")).lastPathSegment?.substringAfterLast('/')?.take(40) ?: "video", Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                SimgeButon(Icons.Rounded.Close) { kaydet(null) }
            }
            Spacer(Modifier.height(12.dp))
            if (mesgul) {
                Text(if (kucult && yuzde in 0..99) stringResource(R.string.y_kucultuluyor, yuzde.toString()) else if (yuzde in 0..99) stringResource(R.string.y_yukleniyor, yuzde.toString()) else stringResource(R.string.y_izliyor), fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp)); Cubuk(if (yuzde in 0..99) yuzde / 100.0 else 1.0)
            } else AnaButon(stringResource(R.string.geminiAnalizEt), Modifier.fillMaxWidth(), Icons.Rounded.AutoAwesome) {
                hata = null; is_ { try {
                    val u = Uri.parse(o.optString("uri"))
                    val onb = o.optString("dosyaUri").takeIf { it.isNotBlank() && System.currentTimeMillis() - o.optLong("dosyaZaman") < 40 * 3_600_000L }
                    val d = if (onb != null) Gemini.Dosya(onb, o.optString("dosyaMime", "video/mp4")) else Gemini.videoYukle(c, u, o.optString("mime").ifBlank { "video/mp4" }.replace("video/*", "video/mp4"), { yuzde = it; kucult = false }, { yuzde = 100 }, { yuzde = it; kucult = true })
                    if (!d.dogrudan) o.put("dosyaUri", d.uri).put("dosyaMime", d.mime).put("dosyaZaman", System.currentTimeMillis())
                    val r = Gemini.json(Gemini.istem(Istem2.video, Istem2.platformAdi(p), Ayar.nisMetni(), Ayar.icerikDili, Istem2.kurallar(p)), .7, d)
                    kaydet(JSONObject(o.toString()).put("sonuc", r).put("p", p))
                } catch (e: Exception) { hata = e } finally { yuzde = -1 } }
            }
        }
        hata?.let { HataKutusu(it) }
        return
    }
    // Düzenle + paylaş
    val sinir = if (p == Hesaplar.IG) 5 else 6
    var aciklama by remember(sonuc) { mutableStateOf(sonuc.optString("aciklama")) }
    var etiketler by remember(sonuc) { mutableStateOf(etiketDuzelt(sonuc.optJSONArray("hashtagler").yazi()).take(sinir)) }
    val tum = remember(sonuc) { etiketDuzelt(sonuc.optJSONArray("hashtagler").yazi()) }
    if (sonuc.has("puan")) Kart {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PuanHalkasi(sonuc.optInt("puan"), stringResource(R.string.viralPuan), 84.dp); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(sonuc.optString("ozet"), fontSize = 13.5.sp); Soluk(sonuc.optString("puanNeden"), Modifier.padding(top = 4.dp)) }
        }
    }
    sonuc.optJSONArray("kancalar").yazi().takeIf { it.isNotEmpty() }?.let { l ->
        Kart { KartBaslik("🎣 " + stringResource(R.string.ekranYazisi)); l.forEach { k -> Row(Modifier.fillMaxWidth().clickable { kopyala(c, k); bildir(c.getString(R.string.kopyalandi)) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Text(k, Modifier.weight(1f), fontWeight = FontWeight.SemiBold); Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp), tint = LocalEk.current.soluk) } } }
    }
    Kart {
        KartBaslik(stringResource(R.string.aciklama), Icons.AutoMirrored.Rounded.Notes)
        Girdi(aciklama, { aciklama = it }, satir = 5)
        Etiket(stringResource(R.string.hashtagler) + " (${etiketler.size}/$sinir)")
        Etiketler(tum, etiketler.toSet()) { t -> etiketler = if (t in etiketler) etiketler - t else if (etiketler.size < sinir) etiketler + t else { bildir(c.getString(R.string.etiketSiniri, sinir.toString())); etiketler } }
        sonuc.optJSONArray("anahtarKelimeler").yazi().takeIf { it.isNotEmpty() }?.let { Etiket("🔎 " + stringResource(R.string.ekrandaSoyle)); Etiketler(it) }
    }
    val ek = listOfNotNull(sonuc.optString("kapakAni").takeIf { it.isNotBlank() }?.let { "🖼 " + it }, sonuc.optString("ses").takeIf { it.isNotBlank() }?.let { "🎵 " + it }) + sonuc.optJSONArray("ipuclari").yazi().map { "✂️ $it" }
    if (ek.isNotEmpty()) Kart { KartBaslik("💡 " + stringResource(R.string.oneriler)); ek.forEach { Text(it, fontSize = 13.5.sp, modifier = Modifier.padding(vertical = 3.dp)) } }
    val metin = (aciklama.trim() + "\n\n" + etiketler.joinToString(" ")).trim()
    val uri = o.optString("uri")
    if (uri.isNotBlank()) {
        AnaButon(stringResource(R.string.uygulamadaPaylas, platformAdi(p)), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.AutoMirrored.Rounded.Send) {
            if (uygulamayaGonder(c, p, Uri.parse(uri), o.optString("mime"), metin)) { bildir(c.getString(R.string.aciklamaPanoda)); kaydet(JSONObject(o.toString()).put("paylasildi", true)) }
        }
        val diger = if (p == Hesaplar.IG) Hesaplar.TT else Hesaplar.IG
        IkinciButon(stringResource(R.string.uygulamadaPaylas, platformAdi(diger)), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.Rounded.Share) {
            if (uygulamayaGonder(c, diger, Uri.parse(uri), o.optString("mime"), metin)) bildir(c.getString(R.string.aciklamaPanoda))
        }
    } else IkinciButon(stringResource(R.string.metniKopyala), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.Rounded.ContentCopy) { kopyala(c, metin); bildir(c.getString(R.string.kopyalandi)) }
    Soluk(stringResource(R.string.paylasNot), Modifier.padding(4.dp))
    IkinciButon(stringResource(R.string.yeniVideo), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.Rounded.Refresh, cizgili = true) { kaydet(null) }
}

/* ---------- AI kapak üretici ---------- */
fun resimKucult(c: Context, u: Uri): Pair<String, String>? = try {
    val b = c.contentResolver.openInputStream(u)!!.use { BitmapFactory.decodeStream(it) }
    val o = 1024f / maxOf(b.width, b.height)
    val k = if (o < 1) Bitmap.createScaledBitmap(b, (b.width * o).toInt(), (b.height * o).toInt(), true) else b
    val s = ByteArrayOutputStream(); k.compress(Bitmap.CompressFormat.JPEG, 88, s)
    "image/jpeg" to android.util.Base64.encodeToString(s.toByteArray(), android.util.Base64.NO_WRAP)
} catch (_: Exception) { null }

/** Galeriye kaydeder (Resimler/KanalKocu); içerik adresini döner */
fun galeriyeKaydet(c: Context, veri: ByteArray, ad: String = "kapak_" + System.currentTimeMillis()): Uri? = try {
    val bmp = BitmapFactory.decodeByteArray(veri, 0, veri.size)
    if (Build.VERSION.SDK_INT >= 29) {
        val cv = ContentValues().apply { put(MediaStore.Images.Media.DISPLAY_NAME, "$ad.jpg"); put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg"); put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/KanalKocu") }
        val u = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv)!!
        c.contentResolver.openOutputStream(u)!!.use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }; u
    } else {
        @Suppress("DEPRECATION")
        Uri.parse(MediaStore.Images.Media.insertImage(c.contentResolver, bmp, ad, null))
    }
} catch (_: Exception) { null }

/** Şablon kapak yazısı düzenleyici: konum (üst/orta/alt + ince ayar), büyüklük, vurgu rengi */
@Composable
fun SablonDuzenleyici(a: SablonKapak.Ayar, dikey: Boolean, degis: (SablonKapak.Ayar) -> Unit) {
    val e = LocalEk.current
    val varsayilan = if (dikey) 0.30f else 0.28f
    var konum by remember(a) { mutableFloatStateOf(if (a.konum < 0) varsayilan else a.konum) }
    var olcek by remember(a) { mutableFloatStateOf(a.olcek) }
    KartBaslik(stringResource(R.string.yaziyiDuzenle), Icons.Rounded.TextFields)
    Etiket(stringResource(R.string.yaziKonumu))
    val hazir = listOf(stringResource(R.string.ust) to (if (dikey) 0.18f else 0.2f), stringResource(R.string.orta2) to 0.5f, stringResource(R.string.alt) to (if (dikey) 0.70f else 0.8f))
    Sekmeler(hazir.map { it.first }, hazir.indexOfFirst { kotlin.math.abs(it.second - konum) < 0.08f }) { i -> konum = hazir[i].second; degis(a.copy(konum = konum)) }
    Slider(konum, { konum = it }, valueRange = 0.08f..0.92f, onValueChangeFinished = { degis(a.copy(konum = konum)) },
        colors = SliderDefaults.colors(thumbColor = Renk.vurgu, activeTrackColor = Renk.vurgu, inactiveTrackColor = e.kart2))
    Etiket(stringResource(R.string.yaziBuyuklugu) + " · " + (olcek * 100).toInt() + "%")
    Slider(olcek, { olcek = it }, valueRange = 0.6f..1.5f, onValueChangeFinished = { degis(a.copy(olcek = olcek)) },
        colors = SliderDefaults.colors(thumbColor = Renk.vurgu, activeTrackColor = Renk.vurgu, inactiveTrackColor = e.kart2))
    Etiket(stringResource(R.string.vurguRengi))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        SablonKapak.VURGU.forEachIndexed { i, r ->
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(50)).background(Color(r)).border(if (a.renk == i) 3.dp else 1.dp, if (a.renk == i) Renk.vurgu else e.cizgi, RoundedCornerShape(50)).clickable { degis(a.copy(renk = i)) })
        }
    }
}

@Composable
private fun VideoSecSayfasi(kapat: () -> Unit, sec: (com.benim.kanalkocu.veri.Video) -> Unit) {
    AltSayfa(kapat) {
        Text(stringResource(R.string.videolarimdanSec), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Yukle("kapakVideolar", iskelet = { Iskelet(64.dp, 4) }, yukle = {
            val idler = if (Ayar.googleBagli) YT.sonYuklemelerim(20).map { it.id } else YT.kanalim(60)?.let { k -> YT.sonVideolar(k.y, 20, 30).map { it.id } } ?: emptyList()
            YT.videolar(idler, 5).sortedByDescending { it.yayin }
        }) { l, _ ->
            if (l.isEmpty()) Soluk(stringResource(R.string.videoYok))
            l.forEach { v ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { sec(v); kapat() }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(v.resim, null, Modifier.width(104.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)).background(LocalEk.current.kart2), contentScale = ContentScale.Crop)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) { Text(v.baslik, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis); Soluk(Bicim.kisa(v.izl) + " " + stringResource(R.string.izlenme) + " · " + Bicim.goreli(v.yayin)) }
                }
            }
        }
    }
}

@Composable
fun KapakUretEkrani() {
    val c = LocalContext.current; val bildir = LocalBildir.current
    if (!aiVarMi()) return
    val p = Hesaplar.platform
    var dikey by remember { mutableStateOf(p != "yt" || Ayar.s("shorts", "1") == "1") }
    var konu by remember { mutableStateOf(Ayar.s("kpKonu")) }
    var yazi by remember { mutableStateOf("") }
    var tarz by remember { mutableIntStateOf(0) }
    var referans by remember { mutableStateOf<Pair<String, String>?>(null) }
    var refBmp by remember { mutableStateOf<Bitmap?>(null) }
    var sablonla by remember { mutableStateOf(false) }
    var sAyar by remember { mutableStateOf(SablonKapak.Ayar()) }
    var resim by remember { mutableStateOf<ByteArray?>(null) }
    var oneriler by remember { mutableStateOf<List<String>>(emptyList()) }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    val (mesgul, is_) = rememberIs()
    val (m2, is2) = rememberIs()
    val (m3, is3) = rememberIs()
    var secilen by remember { mutableStateOf<com.benim.kanalkocu.veri.Video?>(null) }
    var videoSec by remember { mutableStateOf(false) }
    val tarzlar = listOf(
        R.string.tzCanli to "vivid, high-energy YouTube thumbnail look, glowing rim light",
        R.string.tzSinematik to "cinematic, dramatic lighting, film still, shallow depth of field",
        R.string.tzMinimal to "clean minimal design, flat background, one bold object",
        R.string.tzBilim to "futuristic science / tech, neon accents, 3D render",
        R.string.tzKomik to "funny, exaggerated expressions, meme energy, bold outlines"
    )
    /** Önce yapay zekâ görseli; kota yoksa (ücretsiz anahtar) telefonda şablon kapak çizilir */
    suspend fun uret(sablon: Boolean): ByteArray {
        if (!sablon) try {
            sablonla = false
            return Gemini.resimUret(Istem2.kapak(p, konu, yazi, tarzlar[tarz].second, dikey, referans != null), referans, if (dikey) "9:16" else "16:9")
        } catch (e: ApiHata) { if (e.kod == "aiYok") throw e }
        sablonla = true
        val y = yazi.ifBlank {
            try { Gemini.dizi(Gemini.json("Write 6 ultra-short, curiosity-driven cover texts (2-4 words, no hashtags, no emojis) for a video about: $konu. Language: ${Ayar.icerikDili}. Return ONLY JSON {\"liste\":[\"...\"]}", 1.0), "liste").yazi().also { oneriler = it }.firstOrNull() }
            catch (_: Exception) { null } ?: konu.split(Regex("\\s+")).take(4).joinToString(" ")
        }
        if (yazi.isBlank()) yazi = y
        sAyar = sAyar.copy(renk = tarz % SablonKapak.VURGU.size)
        return Kapak.jpeg(SablonKapak.ciz(refBmp, y, dikey, ayar = sAyar))
    }
    Kart {
        KartBaslik(stringResource(R.string.kapakUretici), Icons.Rounded.AutoAwesome)
        Soluk(stringResource(R.string.kapakUreticiA))
        if (p == "yt") {
            Spacer(Modifier.height(10.dp))
            IkinciButon(stringResource(R.string.videolarimdanSec), Modifier.fillMaxWidth(), Icons.Rounded.VideoLibrary) { videoSec = true }
            secilen?.let { v ->
                Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(LocalEk.current.kart2).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(v.resim, null, Modifier.width(72.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)), contentScale = ContentScale.Crop)
                    Spacer(Modifier.width(8.dp)); Text(v.baslik, Modifier.weight(1f), fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    SimgeButon(Icons.Rounded.Close) { secilen = null }
                }
            }
        }
        Etiket(stringResource(R.string.videoKonusu))
        Girdi(konu, { konu = it }, ipucu = stringResource(R.string.videoNeAnlatiyor), satir = 2)
        Etiket(stringResource(R.string.kapakYazi))
        Girdi(yazi, { yazi = it }, ipucu = stringResource(R.string.kapakYazisiIpucu))
        Row(Modifier.padding(top = 6.dp)) {
            IkinciButon(stringResource(R.string.yaziOner), kucuk = true, simge = Icons.Rounded.AutoAwesome, mesgul = m2) {
                if (konu.isBlank()) return@IkinciButon
                is2 { try {
                    val r = Gemini.json("Write 6 ultra-short, curiosity-driven cover texts (2-5 words, no hashtags, no emojis) for a ${Istem2.platformAdi(p)} video about: $konu. Language: ${Ayar.icerikDili}. Return ONLY JSON {\"liste\":[\"...\"]}", 1.0)
                    oneriler = Gemini.dizi(r, "liste").yazi()
                } catch (e: Exception) { hata = e } }
            }
        }
        if (oneriler.isNotEmpty()) CipSatiri(oneriler, yazi, { it }) { yazi = it }
        Etiket(stringResource(R.string.tarz))
        CipSatiri(tarzlar.indices.toList(), tarz, { c.getString(tarzlar[it].first) }) { tarz = it }
        Etiket(stringResource(R.string.boyut))
        Sekmeler(listOf("9:16 Shorts · Reels · TikTok", "16:9 YouTube"), if (dikey) 0 else 1) { dikey = it == 0 }
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IkinciButon(stringResource(if (referans == null) R.string.fotoEkle else R.string.fotoEklendi), kucuk = true, simge = Icons.Rounded.AddPhotoAlternate) {
                is_ { Telefon.resimSec()?.let { u -> referans = resimKucult(c, u); refBmp = try { c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it) } } catch (_: Exception) { null } } }
            }
            if (referans != null) { Spacer(Modifier.width(6.dp)); SimgeButon(Icons.Rounded.Close) { referans = null; refBmp = null } }
        }
        Soluk(stringResource(R.string.fotoEkleA), Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        AnaButon(stringResource(R.string.kapakUret), Modifier.fillMaxWidth(), Icons.Rounded.Brush, mesgul = mesgul) {
            if (konu.isBlank()) { bildir(c.getString(R.string.konuYaz)); return@AnaButon }
            hata = null; Ayar.koy("kpKonu", konu)
            is_ { try { resim = uret(false) } catch (e: Exception) { hata = e } }
        }
    }
    if (!mesgul && resim == null) IkinciButon(stringResource(R.string.sablonKapak), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.Rounded.Bolt) {
        if (konu.isBlank()) { bildir(c.getString(R.string.konuYaz)); return@IkinciButon }
        hata = null; is_ { try { resim = uret(true) } catch (e: Exception) { hata = e } }
    }
    if (sablonla && resim != null) {
        Bilgi("⚡ " + stringResource(R.string.sablonKapakBilgi))
        // Yazı / ayar değişince şablonu yeniden çiz
        LaunchedEffect(sAyar, yazi, dikey, refBmp) {
            if (yazi.isNotBlank()) resim = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { Kapak.jpeg(SablonKapak.ciz(refBmp, yazi, dikey, ayar = sAyar)) }
        }
        Kart { SablonDuzenleyici(sAyar, dikey) { sAyar = it } }
    }
    if (mesgul) Calisiyor(stringResource(R.string.kapakCiziliyor))
    hata?.let { HataKutusu(it) }
    if (videoSec) VideoSecSayfasi({ videoSec = false }) { v ->
        secilen = v; dikey = v.kisa; yazi = ""; resim = null
        konu = v.baslik + (v.aciklama.lineSequence().firstOrNull { it.isNotBlank() && !it.trim().startsWith("#") }?.let { ". " + it.take(200) } ?: "")
        is_ { Kapak.indir(v.resim)?.let { refBmp = it; referans = Kapak.referans(it) } }
    }
    resim?.let { veri ->
        val bmp = remember(veri) { BitmapFactory.decodeByteArray(veri, 0, veri.size) }
        if (bmp != null) Kart {
            Image(bmp.asImageBitmap(), null, Modifier.fillMaxWidth(if (dikey) .62f else 1f).align(Alignment.CenterHorizontally).aspectRatio(bmp.width.toFloat() / bmp.height).clip(RoundedCornerShape(14.dp)), contentScale = ContentScale.Fit)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AnaButon(stringResource(R.string.galeriyeKaydet), Modifier.weight(1f), Icons.Rounded.Download) {
                    bildir(c.getString(if (galeriyeKaydet(c, veri) != null) R.string.kaydedildi else R.string.kaydedilemedi))
                }
                IkinciButon("", simge = Icons.Rounded.Share) {
                    galeriyeKaydet(c, veri)?.let { u -> try { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, u).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)) } catch (_: Exception) {} }
                }
                IkinciButon("", simge = Icons.Rounded.Refresh, mesgul = mesgul) {
                    is_ { try { resim = uret(false) } catch (e: Exception) { hata = e } }
                }
            }
            secilen?.let { v ->
                Spacer(Modifier.height(8.dp))
                AnaButon(stringResource(R.string.buVideoyaUygula), Modifier.fillMaxWidth(), Icons.Rounded.Upload, mesgul = m3) {
                    is3 { try { YT.kapakYukle(v.id, Kapak.jpeg(veri)); bildir(c.getString(R.string.kapakUygulandi)) } catch (e: Exception) { hata = e } }
                }
            }
        }
    }
}
