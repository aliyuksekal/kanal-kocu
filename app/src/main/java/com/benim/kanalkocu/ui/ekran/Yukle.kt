package com.benim.kanalkocu.ui.ekran

import com.benim.kanalkocu.veri.ApiHata
import com.benim.kanalkocu.veri.SablonKapak
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Brush
import com.benim.kanalkocu.ui.Sekmeler
import com.benim.kanalkocu.veri.Istem2
import com.benim.kanalkocu.veri.Kapak
import androidx.compose.runtime.mutableLongStateOf
import android.graphics.BitmapFactory
import com.benim.kanalkocu.ui.KartBaslik
import com.benim.kanalkocu.ui.Rota
import com.benim.kanalkocu.ui.LocalGezgin
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Share
import com.benim.kanalkocu.ui.Adimlar
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.benim.kanalkocu.R
import com.benim.kanalkocu.Telefon
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Gemini
import com.benim.kanalkocu.veri.Istem
import com.benim.kanalkocu.veri.Puan
import com.benim.kanalkocu.veri.YT
import com.benim.kanalkocu.veri.Yukleme
import com.benim.kanalkocu.veri.hataMetni
import com.benim.kanalkocu.veri.metinler
import com.benim.kanalkocu.veri.nesneler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private fun isAl(): JSONObject? = Ayar.nesne("yuklemeIsi")
private fun isKoy(o: JSONObject?) = Ayar.nesneKoy("yuklemeIsi", o)
private fun ceviriDilleri(dil: String) = listOf("en", "de", "fr", "es", "pt", "it").filter { it != dil }.take(5)

/** Başlık/açıklama için seçilebilen diller: kod, görünen ad, Gemini'ye giden İngilizce ad */
internal val META_DILLERI = listOf(
    Triple("en", "English", "English"), Triple("tr", "Türkçe", "Turkish"), Triple("de", "Deutsch", "German"), Triple("es", "Español", "Spanish"),
    Triple("fr", "Français", "French"), Triple("pt", "Português", "Portuguese"), Triple("it", "Italiano", "Italian"), Triple("ru", "Русский", "Russian"),
    Triple("ar", "العربية", "Arabic"), Triple("hi", "हिन्दी", "Hindi"), Triple("id", "Bahasa Indonesia", "Indonesian"), Triple("ja", "日本語", "Japanese"),
    Triple("ko", "한국어", "Korean"), Triple("uz", "Oʻzbek", "Uzbek"), Triple("zh", "中文", "Chinese")
)

/** Seçilen videonun bilgileri */
private suspend fun videoBilgisi(c: Context, u: Uri): JSONObject = withContext(Dispatchers.IO) {
    val o = JSONObject().put("uri", u.toString()).put("mime", c.contentResolver.getType(u) ?: "video/mp4")
    try { c.contentResolver.query(u, null, null, null, null)?.use { k -> if (k.moveToFirst()) {
        k.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { o.put("ad", k.getString(it)) }
        k.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 && !k.isNull(it) }?.let { o.put("boyut", k.getLong(it)) } } } } catch (_: Exception) {}
    val m = MediaMetadataRetriever()
    try {
        m.setDataSource(c, u)
        var w = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        var h = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val don = m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
        if (don == "90" || don == "270") { val x = w; w = h; h = x }
        o.put("sure", m.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0).put("en", w).put("boy", h)
    } catch (_: Exception) {} finally { try { m.release() } catch (_: Exception) {} }
    o
}

private suspend fun kare(c: Context, u: String): Bitmap? = withContext(Dispatchers.IO) {
    val m = MediaMetadataRetriever()
    try { m.setDataSource(c, Uri.parse(u)); m.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let { Bitmap.createScaledBitmap(it, 360, maxOf(1, it.height * 360 / it.width), true) } }
    catch (_: Exception) { null } finally { try { m.release() } catch (_: Exception) {} }
}

@Composable
fun YukleEkrani() {
    Ayar.surum
    val is_ = isAl()
    Adimlar(listOf(stringResource(R.string.adimSec), stringResource(R.string.adimAnaliz), stringResource(R.string.adimDuzenle), "YouTube"),
        when (is_?.optString("asama")) { null -> 0; "secildi" -> 1; "hazir" -> 2; else -> 3 })
    when (is_?.optString("asama")) {
        null -> Baslangic()
        "secildi" -> Secildi(is_)
        "hazir" -> Duzenle(is_)
        "youtube" -> Bekle(is_)
        else -> Bitti(is_)
    }
}

@Composable
private fun Baslangic() {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    val (mesgul, calistir) = rememberIs()
    Kart(dolgu = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(64.dp).clip(RoundedCornerShape(20.dp)).background(Renk.gradyan), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Upload, null, tint = Color.White, modifier = Modifier.size(32.dp)) }
            Spacer(Modifier.size(12.dp)); Text(stringResource(R.string.yukle), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Soluk(stringResource(R.string.y_secA), Modifier.padding(vertical = 8.dp), hiza = TextAlign.Center)
            AnaButon(stringResource(R.string.y_sec), Modifier.fillMaxWidth(), Icons.Rounded.Add, mesgul) {
                calistir {
                    val u = Telefon.videoSec() ?: return@calistir
                    val b = videoBilgisi(c, u)
                    if (b.optLong("boyut") > 2_000_000_000) { bildir(c.getString(R.string.y_buyuk)); return@calistir }
                    isKoy(JSONObject().put("asama", "secildi").put("video", b).put("not", "").put("ceviri", true))
                }
            }
        }
    }
    Kart { listOf(R.string.y_adim1, R.string.y_adim2, R.string.y_adim3, R.string.y_adim4).forEachIndexed { i, s -> Adim(i + 1, stringResource(s)) } }
    if (Ayar.aiAnahtar.isBlank()) HataBilgi(stringResource(R.string.aiGerekliA), stringResource(R.string.aiAnahtarEkle)) { g.git("ayarlar") }
    if (!Ayar.googleBagli) HataBilgi(stringResource(R.string.y_googleGerek), stringResource(R.string.googleIleBaglan)) { g.git("googleBagla") }
}

@Composable
fun Adim(no: Int, metin: String, ek: @Composable (() -> Unit)? = null) {
    Row(Modifier.padding(vertical = 6.dp)) {
        Box(Modifier.size(26.dp).clip(RoundedCornerShape(50)).background(LocalEk.current.kart2), contentAlignment = Alignment.Center) { Text("$no", color = Renk.vurgu, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) { Text(metin, fontSize = 14.5.sp); if (ek != null) { Spacer(Modifier.size(6.dp)); ek() } }
    }
}

@Composable
private fun HataBilgi(metin: String, dugme: String, tikla: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(14.dp)).background(Renk.kirmizi.copy(.1f)).padding(12.dp)) {
        Text(metin, fontSize = 14.sp); Spacer(Modifier.size(8.dp)); AnaButon(dugme, tikla = tikla)
    }
}

@Composable
private fun VideoKarti(v: JSONObject) {
    val c = LocalContext.current
    val k by produceState<Bitmap?>(null, v.optString("uri")) { value = kare(c, v.optString("uri")) }
    val kisa = v.optLong("sure") <= 180_000
    val dikey = v.optInt("boy", 16) > v.optInt("en", 9)
    Kart {
        Row {
            Box(Modifier.width(if (dikey) 84.dp else 150.dp).aspectRatio(if (dikey) 9f / 16f else 16f / 9f).clip(RoundedCornerShape(12.dp)).background(Color.Black)) {
                k?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(v.optString("ad", "video"), fontWeight = FontWeight.Bold, maxLines = 1)
                Soluk(Bicim.sure((v.optLong("sure") / 1000).toInt()) + " · " + Bicim.boyut(v.optLong("boyut")) + if (v.optInt("en") > 0) " · ${v.optInt("en")}×${v.optInt("boy")}" else "")
                Spacer(Modifier.size(8.dp)); Rozet(if (kisa) "⚡ Shorts" else "🎬 " + stringResource(R.string.uzunVideo), if (kisa) RozetTur.YESIL else RozetTur.NORMAL)
            }
        }
    }
}

@Composable
private fun Secildi(is_: JSONObject) {
    val c = LocalContext.current
    val v = is_.optJSONObject("video") ?: JSONObject()
    var not by remember { mutableStateOf(is_.optString("not")) }
    var ceviri by remember { mutableStateOf(is_.optBoolean("ceviri", true)) }
    var dil by remember { mutableStateOf(is_.optString("dil").ifBlank { Ayar.s("yukDil", Ayar.icerikDili) }) }
    var durum by remember { mutableStateOf<String?>(null) }
    var ilerleme by remember { mutableStateOf<Int?>(null) }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    val (mesgul, calistir) = rememberIs()
    val dosya = is_.optJSONObject("dosya")?.takeIf { System.currentTimeMillis() - it.optLong("z") < 40 * 3_600_000L }
    VideoKarti(v)
    Kart {
        // Gemini'ye göndermeden önce dil sorulur
        Etiket("🌐 " + stringResource(R.string.y_dilSor)); Soluk(stringResource(R.string.y_dilA))
        CipSatiri(META_DILLERI, META_DILLERI.firstOrNull { it.first == dil }, { it.second }) { t ->
            dil = t.first; Ayar.koy("yukDil", t.first); isKoy(JSONObject((isAl() ?: is_).toString()).put("dil", t.first))
        }
        Spacer(Modifier.size(10.dp))
        Etiket(stringResource(R.string.y_not)); Girdi(not, { not = it; isKoy(JSONObject((isAl() ?: is_).toString()).put("not", it)) }, ipucu = stringResource(R.string.y_notOrnek), satir = 2)
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(stringResource(R.string.y_cevirEkle), fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Soluk(ceviriDilleri(dil).joinToString(", ").uppercase()) }
            Cip(stringResource(if (ceviri) R.string.acik2 else R.string.kapali), ceviri) { ceviri = !ceviri; isKoy(JSONObject((isAl() ?: is_).toString()).put("ceviri", ceviri)) }
        }
        Spacer(Modifier.size(12.dp))
        AnaButon(stringResource(R.string.y_analiz), Modifier.fillMaxWidth(), Icons.Rounded.AutoAwesome, mesgul) {
            calistir {
                hata = null
                try {
                    val d = dosya?.takeIf { it.optString("uri").isNotBlank() }?.let { Gemini.Dosya(it.optString("uri"), it.optString("mime")) } ?: run {
                        durum = c.getString(R.string.y_yukleniyor, "0"); ilerleme = 0
                        val x = Gemini.videoYukle(c, Uri.parse(v.optString("uri")), v.optString("mime", "video/mp4"), { ilerleme = it; durum = c.getString(R.string.y_yukleniyor, it.toString()) }, { ilerleme = null; durum = c.getString(R.string.y_isleniyor) },
                            { ilerleme = it; durum = c.getString(R.string.y_kucultuluyor, it.toString()) })
                        if (!x.dogrudan) isKoy(JSONObject(isAl().toString()).put("dosya", JSONObject().put("uri", x.uri).put("mime", x.mime).put("z", System.currentTimeMillis()))); x
                    }
                    ilerleme = null; durum = c.getString(R.string.y_dusunuyor)
                    val kisa = v.optLong("sure") <= 180_000
                    val dilAdi = META_DILLERI.firstOrNull { it.first == dil }?.third ?: dil
                    val r = Gemini.json(Gemini.istem(Istem.aiVideoIstem, Ayar.nisMetni(), "$dil ($dilAdi) - write ALL titles, description, hashtags, tags and keyword in $dilAdi", if (kisa) "YouTube Shorts (vertical, under 3 minutes)" else "long-form YouTube video", not.ifBlank { "-" }, if (ceviri) ceviriDilleri(dil).joinToString(", ") else "none"), .7, d)
                    val basliklar = Gemini.dizi(r, "basliklar", "titles").metinler().filter { it.isNotBlank() }
                    val hash = Gemini.dizi(r, "hashtagler", "hashtags").metinler().map { "#" + it.trimStart('#').replace(Regex("\\s+"), "") }
                    var ac = r.optString("aciklama").ifBlank { r.optString("description") }
                    val eksik = hash.filter { !ac.lowercase().contains(it.lowercase()) }
                    if (eksik.isNotEmpty()) ac = ac.trim() + "\n\n" + eksik.joinToString(" ")
                    val paket = JSONObject().put("dil", dil).put("kisa", kisa).put("ozet", r.optString("ozet")).put("kelime", r.optString("kelime").ifBlank { r.optString("keyword") })
                        .put("basliklar", JSONArray(basliklar)).put("baslik", basliklar.firstOrNull() ?: "").put("aciklama", ac.trim())
                        .put("etiketler", JSONArray(Puan.etiketSigdir(Gemini.dizi(r, "etiketler", "tags").metinler())))
                        .put("ceviriler", if (ceviri) JSONArray(Gemini.dizi(r, "ceviriler", "translations").nesneler().map { JSONObject().put("dil", it.optString("dil").ifBlank { it.optString("lang") }).put("baslik", it.optString("baslik").ifBlank { it.optString("title") }).put("aciklama", it.optString("aciklama").ifBlank { it.optString("description") }) }) else JSONArray())
                        .put("kapakAni", r.optString("kapakAni")).put("ipuclari", Gemini.dizi(r, "ipuclari", "tips"))
                    isKoy(JSONObject(isAl().toString()).put("asama", "hazir").put("paket", paket))
                } catch (e: Exception) { hata = e } finally { durum = null; ilerleme = null }
            }
        }
        if (dosya != null && durum == null) Soluk("✓ " + stringResource(R.string.y_zatenYuklu), Modifier.padding(top = 8.dp))
        durum?.let { Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) { CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp); Spacer(Modifier.width(10.dp)); Text(it, fontSize = 13.5.sp) } }
        ilerleme?.let { Cubuk(it / 100.0, Modifier.padding(top = 8.dp)) }
        hata?.let { HataKutusu(it) }
    }
    IkinciButon(stringResource(R.string.y_digerVideo), Modifier.fillMaxWidth(), cizgili = true) { isKoy(null) }
}

@Composable
private fun Duzenle(is_: JSONObject) {
    val c = LocalContext.current; val g = LocalGezgin.current; val bildir = LocalBildir.current
    val p = is_.optJSONObject("paket") ?: JSONObject()
    var baslik by remember { mutableStateOf(p.optString("baslik")) }
    var aciklama by remember { mutableStateOf(p.optString("aciklama")) }
    var etiket by remember { mutableStateOf(p.optJSONArray("etiketler").metinler().joinToString(", ")) }
    var vazgec by remember { mutableStateOf(false) }
    LaunchedEffect(baslik, aciklama, etiket) {
        isKoy(JSONObject(is_.toString()).put("paket", JSONObject(p.toString()).put("baslik", baslik).put("aciklama", aciklama).put("etiketler", JSONArray(etiket.split(Regex("[,\n]")).map { it.trim() }.filter { it.isNotEmpty() }))))
    }
    val etDizi = etiket.split(Regex("[,\n]")).map { it.trim() }.filter { it.isNotEmpty() }
    val seo = Puan.seo(p.optString("kelime"), baslik, aciklama, etDizi, p.optBoolean("kisa", true)) { metin(c, it) }
    VideoKarti(is_.optJSONObject("video") ?: JSONObject())
    if (p.optString("ozet").isNotBlank()) Kart {
        KartBaslik(stringResource(R.string.y_ozet), Icons.Rounded.AutoAwesome); Text(p.optString("ozet"), fontSize = 14.sp)
        if (p.optString("kapakAni").isNotBlank()) Text("🖼 " + stringResource(R.string.y_kapakAni) + ": " + p.optString("kapakAni"), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
    }
    Kart { Row(verticalAlignment = Alignment.CenterVertically) { PuanHalkasi(seo.puan, "SEO"); Spacer(Modifier.width(14.dp)); Column { Text(stringResource(R.string.seoPuani) + ": " + puanEtiketi(seo.puan), fontWeight = FontWeight.Bold); Soluk(stringResource(R.string.hedefKelime) + ": " + p.optString("kelime").ifBlank { "—" }) } } }
    Kart {
        Etiket(stringResource(R.string.y_basliklar))
        Etiketler(p.optJSONArray("basliklar").metinler()) { baslik = it }
        Etiket(stringResource(R.string.baslik) + " (${seo.baslikUzunluk}/100)"); Girdi(baslik, { baslik = it.take(100) })
        Etiket(stringResource(R.string.aciklama)); Girdi(aciklama, { aciklama = it.take(5000) }, satir = 8)
        Etiket(stringResource(R.string.etiketler) + " (${seo.etiketUzunluk}/500)"); Girdi(etiket, { etiket = it }, satir = 3)
    }
    val eksik = seo.maddeler.filter { !it.ok }
    Kart { if (eksik.isEmpty()) Madde(true, stringResource(R.string.y_seoTamam)) else eksik.forEach { Madde(false, it.metin, it.ipucu) } }
    val cev = p.optJSONArray("ceviriler").nesneler()
    if (cev.isNotEmpty()) Kart {
        KartBaslik(stringResource(R.string.y_ceviriler), Icons.Rounded.Translate)
        cev.forEach { x -> Row(Modifier.padding(vertical = 6.dp)) { Rozet(x.optString("dil").uppercase()); Spacer(Modifier.width(10.dp)); Column { Text(x.optString("baslik"), fontWeight = FontWeight.Bold, fontSize = 14.sp); Soluk(x.optString("aciklama"), maxSatir = 2) } } }
    }
    val ip = p.optJSONArray("ipuclari").metinler()
    if (ip.isNotEmpty()) Kart { KartBaslik("💡 " + stringResource(R.string.y_ipuclari)); ip.forEach { Text("• $it", fontSize = 13.5.sp, modifier = Modifier.padding(vertical = 3.dp)) } }
    KapakKarti(is_, baslik)
    Bilgi(stringResource(R.string.y_youtubeA))
    AnaButon(stringResource(R.string.y_youtubeYukle), Modifier.fillMaxWidth(), Icons.Rounded.Upload) {
        if (!Ayar.googleBagli) { g.git("googleBagla"); return@AnaButon }
        kopyala(c, baslik); bildir(c.getString(R.string.y_baslikKopyalandi))
        isKoy(JSONObject(isAl().toString()).put("asama", "youtube").put("baslangic", System.currentTimeMillis()))
        if (!youtubeyeGonder(c, is_.optJSONObject("video") ?: JSONObject(), baslik)) bildir(c.getString(R.string.y_youtubeAcilmadi))
    }
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IkinciButon(stringResource(R.string.y_yenidenAnaliz), simge = Icons.Rounded.Refresh, kucuk = true) { isKoy(JSONObject(is_.toString()).put("asama", "secildi")) }
        IkinciButon(stringResource(R.string.y_vazgec), kucuk = true) { vazgec = true }
    }
    Soluk(stringResource(R.string.y_sentetikNot), Modifier.padding(top = 12.dp))
    if (vazgec) AlertDialog({ vazgec = false }, confirmButton = { TextButton({ isKoy(null); vazgec = false }) { Text(stringResource(R.string.kaldir)) } },
        dismissButton = { TextButton({ vazgec = false }) { Text(stringResource(R.string.y_vazgec)) } }, text = { Text(stringResource(R.string.y_vazgecSor)) })
}

private fun youtubeyeGonder(c: Context, v: JSONObject, baslik: String): Boolean {
    val u = Uri.parse(v.optString("uri"))
    val i = Intent(Intent.ACTION_SEND).setType(v.optString("mime", "video/*")).putExtra(Intent.EXTRA_STREAM, u).putExtra(Intent.EXTRA_TITLE, baslik).putExtra(Intent.EXTRA_SUBJECT, baslik)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    i.clipData = ClipData.newRawUri("", u)
    return try { c.startActivity(Intent(i).setPackage("com.google.android.youtube")); true }
    catch (_: Exception) { try { c.startActivity(Intent.createChooser(i, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)); true } catch (_: Exception) { false } }
}

private fun gizlilikAdi(c: Context, g: String) = when (g) { "private" -> "🔒 " + c.getString(R.string.gizli); "unlisted" -> "🔗 " + c.getString(R.string.listeDisi); "public" -> "🌍 " + c.getString(R.string.acikDurum); else -> g }

@Composable
private fun Bekle(is_: JSONObject) {
    val c = LocalContext.current
    var aday by remember { mutableStateOf<Yukleme?>(null) }
    var liste by remember { mutableStateOf<List<Yukleme>?>(null) }
    var listeAcik by remember { mutableStateOf(false) }
    var bulunamadi by remember { mutableStateOf(false) }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    var tur by remember { mutableStateOf(0) }
    val donus = Telefon.donus.intValue
    val (mesgul, calistir) = rememberIs()
    LaunchedEffect(donus, tur) {
        var deneme = 0
        while (aday == null && deneme < 40) {
            deneme++
            try {
                val l = YT.sonYuklemelerim(10); liste = l; hata = null
                l.firstOrNull { it.yayin >= is_.optLong("baslangic") - 10 * 60_000 }?.let { aday = it; return@LaunchedEffect }
                if (deneme > 2) bulunamadi = true
            } catch (e: Exception) { hata = e; return@LaunchedEffect }
            delay(15_000)
        }
    }
    val a = aday
    if (a == null) Kart {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp); Spacer(Modifier.size(10.dp))
            Text(stringResource(if (bulunamadi) R.string.y_bulunamadi else R.string.y_bekleniyor), fontSize = 14.sp, textAlign = TextAlign.Center)
        }
        hata?.let { HataKutusu(it) { tur++ } }
    } else Kart {
        KartBaslik(stringResource(R.string.y_buMu))
        Row(Modifier.padding(vertical = 6.dp)) {
            AsyncImage(a.resim, null, Modifier.width(132.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(LocalEk.current.kart2), contentScale = ContentScale.Crop)
            Spacer(Modifier.width(10.dp)); Column { Text(a.baslik, fontWeight = FontWeight.SemiBold, maxLines = 2); Soluk(Bicim.goreli(a.yayin) + " · " + gizlilikAdi(c, a.gizlilik)) }
        }
        AnaButon(stringResource(R.string.y_evetUygula), Modifier.fillMaxWidth(), mesgul = mesgul) {
            calistir {
                hata = null
                try {
                    val p = is_.optJSONObject("paket") ?: JSONObject()
                    val gz = YT.videoyaYaz(a.id, p.optString("baslik"), p.optString("aciklama"), p.optJSONArray("etiketler").metinler(), p.optString("dil", "en"),
                        p.optJSONArray("ceviriler").nesneler().map { Triple(it.optString("dil"), it.optString("baslik"), it.optString("aciklama")) })
                    val f = Ayar.nesneListesi("fikirler").map { if (it.optString("b").equals(p.optString("baslik"), true)) JSONObject(it.toString()).put("d", "yayinda") else it }
                    Ayar.nesneListesiKoy("fikirler", f)
                    val ks = kapakUygula(c, is_, a.id)
                    isKoy(JSONObject(isAl().toString()).put("asama", "bitti").put("videoId", a.id).put("gizlilik", gz).put("kapakSonuc", ks))
                } catch (e: Exception) { hata = e }
            }
        }
        hata?.let { HataKutusu(it) }
    }
    Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IkinciButon(stringResource(R.string.y_yenidenAra), simge = Icons.Rounded.Refresh, kucuk = true) { aday = null; bulunamadi = false; tur++ }
        IkinciButon(stringResource(R.string.y_listedenSec), kucuk = true) { listeAcik = true }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IkinciButon(stringResource(R.string.y_youtubeTekrar), simge = Icons.Rounded.Upload, kucuk = true) { val p = is_.optJSONObject("paket"); kopyala(c, p?.optString("baslik") ?: ""); youtubeyeGonder(c, is_.optJSONObject("video") ?: JSONObject(), p?.optString("baslik") ?: "") }
        IkinciButon(stringResource(R.string.y_bilgilereDon), kucuk = true) { isKoy(JSONObject(is_.toString()).put("asama", "hazir")) }
    }
    Bilgi(stringResource(R.string.y_youtubeA), Modifier.padding(top = 8.dp))
    if (listeAcik) AltSayfa({ listeAcik = false }) {
        Text(stringResource(R.string.y_listedenSec), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        (liste ?: emptyList()).forEach { y ->
            Row(Modifier.fillMaxWidth().clickable { aday = y; listeAcik = false }.padding(vertical = 8.dp)) {
                AsyncImage(y.resim, null, Modifier.width(120.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(LocalEk.current.kart2), contentScale = ContentScale.Crop)
                Spacer(Modifier.width(10.dp)); Column { Text(y.baslik, fontWeight = FontWeight.SemiBold, maxLines = 2); Soluk(Bicim.goreli(y.yayin) + " · " + gizlilikAdi(c, y.gizlilik)) }
            }
        }
    }
}

@Composable
private fun Bitti(is_: JSONObject) {
    val c = LocalContext.current
    Kart(dolgu = 22.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Rounded.CheckCircle, null, tint = Renk.yesil, modifier = Modifier.size(56.dp))
            Text(stringResource(R.string.y_tamam), fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(top = 8.dp))
            Soluk(stringResource(R.string.y_uygulandi), Modifier.padding(vertical = 8.dp), hiza = TextAlign.Center)
            Text(is_.optJSONObject("paket")?.optString("baslik") ?: "", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 12.dp))
            AnaButon(stringResource(R.string.y_studio), Modifier.fillMaxWidth(), Icons.AutoMirrored.Rounded.OpenInNew) { disariAc(c, "https://studio.youtube.com/video/${is_.optString("videoId")}/edit") }
        }
    }
    val ks = is_.optString("kapakSonuc")
    if (ks == "ok") Bilgi("🖼 ✓ " + stringResource(R.string.kapakUygulandi))
    else if (ks.isNotBlank()) {
        val (m, calistir) = rememberIs()
        Bilgi("🖼 ⚠️ " + stringResource(R.string.kapakUygulanamadi) + " " + ks)
        IkinciButon(stringResource(R.string.tekrarDene), Modifier.fillMaxWidth().padding(vertical = 4.dp), Icons.Rounded.Refresh, mesgul = m) {
            calistir { isKoy(JSONObject(isAl().toString()).put("kapakSonuc", kapakUygula(c, is_, is_.optString("videoId")))) }
        }
    }
    Soluk(stringResource(R.string.y_sentetikNot))
    // Uzun videodan YouTube Shorts (en fazla 30 sn)
    ShortsKarti(is_)
    // Aynı videoyu Instagram Reels / TikTok için de hazırla
    val g = LocalGezgin.current
    val vUri = is_.optJSONObject("video")?.optString("uri") ?: is_.optString("uri")
    if (vUri.isNotBlank()) Kart {
        KartBaslik(stringResource(R.string.digerPlatformlar), Icons.Rounded.Share)
        Soluk(stringResource(R.string.digerPlatformlarA))
        Spacer(Modifier.size(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IkinciButon("Reels", Modifier.weight(1f), Icons.Rounded.CameraAlt) { g.git("paylas?u=" + Rota.k(vUri) + "&p=ig") }
            IkinciButon("TikTok", Modifier.weight(1f), Icons.Rounded.MusicNote) { g.git("paylas?u=" + Rota.k(vUri) + "&p=tt") }
        }
    }
    Spacer(Modifier.size(12.dp))
    IkinciButon(stringResource(R.string.y_yeniIs), Modifier.fillMaxWidth(), Icons.Rounded.Add) { isKoy(null) }
}

/** Seçilen kapağı YouTube'a yükler; "ok", "" (kapak yok) ya da hata metni döner */
private suspend fun kapakUygula(c: Context, is_: JSONObject, id: String): String {
    val k = is_.optJSONObject("kapak") ?: return ""
    if (k.optString("tur") !in listOf("kare", "ai")) return ""
    val f = java.io.File(k.optString("dosya")); if (!f.exists() || id.isBlank()) return ""
    return try { YT.kapakYukle(id, f.readBytes()); "ok" } catch (e: Exception) { hataMetni(c, e) }
}

/** Yükleme sırasında kapak: Gemini'nin önerdiği kare otomatik seçilir; istenirse yapay zekâ kapak çizer */
@Composable
private fun KapakKarti(is_: JSONObject, baslik: String) {
    val c = LocalContext.current; val bildir = LocalBildir.current
    val v = is_.optJSONObject("video") ?: JSONObject(); val u = Uri.parse(v.optString("uri"))
    val p = is_.optJSONObject("paket") ?: JSONObject()
    val k0 = is_.optJSONObject("kapak")
    val oneri = remember { Kapak.sureOku(p.optString("kapakAni")) }
    var ms by remember { mutableLongStateOf(k0?.optLong("ms", -1)?.takeIf { it >= 0 } ?: oneri ?: 1000L) }
    var tur by remember { mutableStateOf(k0?.optString("tur") ?: "kare") }
    var kare by remember { mutableStateOf<Bitmap?>(null) }
    var ai by remember { mutableStateOf<Bitmap?>(k0?.takeIf { it.optString("tur") == "ai" }?.let { BitmapFactory.decodeFile(it.optString("dosya")) }) }
    var yazi by remember { mutableStateOf("") }
    var hata by remember { mutableStateOf<Throwable?>(null) }
    var sablon by remember { mutableStateOf(false) }
    var sAyar by remember { mutableStateOf(SablonKapak.Ayar()) }
    val (mesgul, calistir) = rememberIs()
    val sure = remember { Kapak.videoSuresi(c, u) }
    val dikey = p.optBoolean("kisa", true)
    fun kaydet(b: Bitmap, t: String) {
        val f = Kapak.dosyaya(c, "kapak_is_" + t + ".jpg", Kapak.jpeg(b))
        isKoy(JSONObject(isAl().toString()).put("kapak", JSONObject().put("tur", t).put("ms", ms).put("dosya", f.path)))
    }
    LaunchedEffect(ms) { kare = Kapak.kareAl(c, u, ms); kare?.let { if (tur == "kare") kaydet(it, "kare") } }
    Kart {
        KartBaslik(stringResource(R.string.kapak), Icons.Rounded.Image)
        val sekmeler = listOf("kare" to stringResource(R.string.videodanKare), "ai" to stringResource(R.string.aiKapak), "yok" to stringResource(R.string.kapakYok))
        Sekmeler(sekmeler.map { it.second }, sekmeler.indexOfFirst { it.first == tur }.coerceAtLeast(0)) { i ->
            tur = sekmeler[i].first
            when (tur) {
                "kare" -> kare?.let { kaydet(it, "kare") }
                "ai" -> ai?.let { kaydet(it, "ai") }
                else -> isKoy(JSONObject(isAl().toString()).put("kapak", JSONObject().put("tur", "yok")))
            }
        }
        val gorsel = if (tur == "ai") ai else if (tur == "kare") kare else null
        gorsel?.let { b ->
            Image(b.asImageBitmap(), null, Modifier.padding(vertical = 8.dp).fillMaxWidth(if (b.height > b.width) .55f else 1f).align(Alignment.CenterHorizontally)
                .aspectRatio(b.width.toFloat() / b.height).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
        }
        when (tur) {
            "kare" -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                    IkinciButon("-1s", kucuk = true) { ms = (ms - 1000).coerceAtLeast(0) }
                    IkinciButon("-0.2", kucuk = true) { ms = (ms - 200).coerceAtLeast(0) }
                    Text(Kapak.sureYaz(ms), fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
                    IkinciButon("+0.2", kucuk = true) { ms = if (sure > 0) minOf(sure - 100, ms + 200) else ms + 200 }
                    IkinciButon("+1s", kucuk = true) { ms = if (sure > 0) minOf(sure - 100, ms + 1000) else ms + 1000 }
                }
                if (oneri != null) Soluk("✨ " + stringResource(R.string.geminiKareOnerisi, Kapak.sureYaz(oneri)), Modifier.padding(top = 6.dp).fillMaxWidth(), hiza = TextAlign.Center)
            }
            "ai" -> {
                Etiket(stringResource(R.string.kapakYazi)); Girdi(yazi, { yazi = it }, ipucu = stringResource(R.string.kapakYazisiIpucu))
                Spacer(Modifier.size(8.dp))
                AnaButon(stringResource(if (ai == null) R.string.kapakUret else R.string.yenidenUret), Modifier.fillMaxWidth(), Icons.Rounded.Brush, mesgul = mesgul) {
                    hata = null
                    calistir { try {
                        val ref = kare?.let { Kapak.referans(it) }
                        val bmp = try {
                            val veri = Gemini.resimUret(Istem2.kapak("yt", baslik + ". " + p.optString("ozet"), yazi, "vivid, high-energy YouTube thumbnail look, glowing rim light", dikey, ref != null), ref, if (dikey) "9:16" else "16:9")
                            BitmapFactory.decodeByteArray(veri, 0, veri.size)
                        } catch (e: ApiHata) {
                            if (e.kod == "aiYok") throw e
                            // Ücretsiz anahtarda görsel modeli yoksa: kare + büyük yazı ile şablon kapak
                            bildir(c.getString(R.string.sablonKapakBilgi))
                            if (yazi.isBlank()) yazi = baslik.split(Regex("\\s+")).take(4).joinToString(" ")
                            sablon = true
                            SablonKapak.ciz(kare, yazi, dikey, ayar = sAyar)
                        }
                        bmp?.let { ai = it; kaydet(it, "ai") }
                    } catch (e: Exception) { hata = e } }
                }
                Soluk(stringResource(R.string.aiKapakA), Modifier.padding(top = 6.dp))
                if (sablon && ai != null) {
                    LaunchedEffect(sAyar, yazi, ms) {
                        if (yazi.isNotBlank()) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { SablonKapak.ciz(kare, yazi, dikey, ayar = sAyar) }.let { ai = it; kaydet(it, "ai") }
                    }
                    Spacer(Modifier.size(10.dp))
                    SablonDuzenleyici(sAyar, dikey) { sAyar = it }
                }
            }
            else -> Soluk(stringResource(R.string.kapakYokA))
        }
        hata?.let { HataKutusu(it) }
        if (tur != "yok") Soluk(stringResource(R.string.kapakOtomatikNot), Modifier.padding(top = 8.dp))
    }
}
