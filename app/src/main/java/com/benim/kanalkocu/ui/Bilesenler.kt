package com.benim.kanalkocu.ui

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.benim.kanalkocu.R
import com.benim.kanalkocu.veri.Video
import com.benim.kanalkocu.veri.ayarGerekir
import com.benim.kanalkocu.veri.hataMetni
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Ekran ömründen bağımsız işler için uygulama kapsamı */
val UygulamaKapsami = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate)

/** Aşağı çekip yenileme: sayaç artınca açık ekranlardaki veriler yeniden yüklenir */
object Yenileme { var sayac by mutableIntStateOf(0) }

/* ---------- Gezinme ve bildirim ---------- */
class Gezgin(val git: (String) -> Unit, val geri: () -> Unit, val sekme: (String) -> Unit)
val LocalGezgin = staticCompositionLocalOf { Gezgin({}, {}, {}) }
val LocalBildir = staticCompositionLocalOf<(String) -> Unit> { {} }

object Rota {
    fun k(s: String) = Uri.encode(s)
    fun video(id: String) = "video/" + k(id)
    fun kanal(id: String) = "kanal/" + k(id)
    fun kelime(k: String) = "kelimeAnaliz/" + k(k)
    fun seo(p: String = "") = "seo?p=" + k(p)
    fun senaryo(k: String = "") = "senaryo?k=" + k(k)
    fun yorumlar(v: String = "") = "yorumlar?v=" + k(v)
}

/* ---------- Kartlar ve yazılar ---------- */
@Composable
fun Kart(modifier: Modifier = Modifier, dolgu: Dp = 16.dp, tikla: (() -> Unit)? = null, icerik: @Composable ColumnScope.() -> Unit) {
    val e = LocalEk.current
    Column(
        modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(20.dp)).background(e.kart)
            .border(1.dp, e.cizgi, RoundedCornerShape(20.dp)).let { if (tikla != null) it.clickable(onClick = tikla) else it }.padding(dolgu),
        content = icerik
    )
}

@Composable
fun KartBaslik(metin: String, simge: ImageVector? = null, renk: Color = Renk.vurgu, sag: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (simge != null) { Icon(simge, null, tint = renk, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(metin, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        sag()
    }
}

@Composable
fun BolumBaslik(metin: String, sag: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp, start = 2.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(metin, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f)); sag()
    }
}

@Composable
fun Soluk(metin: String, modifier: Modifier = Modifier, maxSatir: Int = Int.MAX_VALUE, hiza: TextAlign? = null) =
    Text(metin, modifier, color = LocalEk.current.soluk, style = MaterialTheme.typography.bodySmall, maxLines = maxSatir, overflow = TextOverflow.Ellipsis, textAlign = hiza)

@Composable
fun Istat(deger: String, etiket: String, modifier: Modifier = Modifier, renk: Color? = null, simge: ImageVector? = null, simgeRenk: Color = Renk.vurgu, alt: @Composable (() -> Unit)? = null) {
    Row(modifier.clip(RoundedCornerShape(16.dp)).background(LocalEk.current.kart2).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        if (simge != null) {
            Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(simgeRenk.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
                Icon(simge, null, tint = simgeRenk, modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(deger, style = BuyukSayi, color = renk ?: MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Soluk(etiket, maxSatir = 2)
            alt?.invoke()
        }
    }
}

@Composable
fun IstatIzgara(vararg ogeler: @Composable (Modifier) -> Unit) {
    ogeler.toList().chunked(2).forEach { s ->
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            s.forEach { it(Modifier.weight(1f)) }
            if (s.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
fun Degisim(oran: Double?, ek: String = "") {
    if (oran == null || !oran.isFinite()) return
    Text((if (oran >= 0) "▲ " else "▼ ") + Bicim.yuzde(kotlin.math.abs(oran)) + ek, color = if (oran >= 0) Renk.yesil else Renk.kirmizi, fontSize = 12.sp, fontWeight = FontWeight.Bold)
}

/* ---------- Düğmeler ---------- */
@Composable
fun AnaButon(metin: String, modifier: Modifier = Modifier, simge: ImageVector? = null, mesgul: Boolean = false, etkin: Boolean = true, tikla: () -> Unit) {
    val h = LocalHapticFeedback.current
    Box(
        modifier.height(52.dp).clip(RoundedCornerShape(16.dp)).background(if (etkin) Renk.gradyan else Brush.linearGradient(listOf(Color.Gray, Color.Gray)))
            .clickable(enabled = etkin && !mesgul) { h.performHapticFeedback(HapticFeedbackType.TextHandleMove); tikla() }.padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (mesgul) CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
        else Row(verticalAlignment = Alignment.CenterVertically) {
            if (simge != null) { Icon(simge, null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
            Text(metin, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun IkinciButon(metin: String, modifier: Modifier = Modifier, simge: ImageVector? = null, kucuk: Boolean = false, cizgili: Boolean = false, mesgul: Boolean = false, renk: Color? = null, tikla: () -> Unit) {
    val e = LocalEk.current
    Box(
        modifier.height(if (kucuk) 38.dp else 46.dp).clip(RoundedCornerShape(12.dp))
            .background(if (cizgili) Color.Transparent else e.kart2).border(if (cizgili) BorderStroke(1.dp, e.cizgi) else BorderStroke(0.dp, Color.Transparent), RoundedCornerShape(12.dp))
            .clickable(enabled = !mesgul, onClick = tikla).padding(horizontal = if (kucuk) 12.dp else 16.dp),
        contentAlignment = Alignment.Center
    ) {
        if (mesgul) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
        else Row(verticalAlignment = Alignment.CenterVertically) {
            if (simge != null) { Icon(simge, null, modifier = Modifier.size(if (kucuk) 16.dp else 18.dp), tint = renk ?: MaterialTheme.colorScheme.onSurface); if (metin.isNotEmpty()) Spacer(Modifier.width(6.dp)) }
            if (metin.isNotEmpty()) Text(metin, fontWeight = FontWeight.SemiBold, fontSize = if (kucuk) 13.sp else 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, color = renk ?: MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun SimgeButon(simge: ImageVector, modifier: Modifier = Modifier, renk: Color? = null, tikla: () -> Unit) {
    Box(modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(LocalEk.current.kart2).clickable(onClick = tikla), contentAlignment = Alignment.Center) {
        Icon(simge, null, modifier = Modifier.size(21.dp), tint = renk ?: MaterialTheme.colorScheme.onSurface)
    }
}

/** Uzun süren bir işi düğmede dönen simgeyle çalıştırır */
@Composable
fun rememberIs(): Pair<Boolean, (suspend () -> Unit) -> Unit> {
    var mesgul by remember { mutableStateOf(false) }
    // Uygulama düzeyinde kapsam: ekrandan çıkılsa ya da uygulama arka plana atılsa da iş yarıda kesilmez
    return mesgul to { is_: suspend () -> Unit -> if (!mesgul) UygulamaKapsami.launch { mesgul = true; try { is_() } finally { mesgul = false } } }
}

/* ---------- Çipler, rozetler, etiketler ---------- */
@Composable
fun Cip(metin: String, secili: Boolean = false, modifier: Modifier = Modifier, tikla: () -> Unit) {
    val e = LocalEk.current
    Box(
        modifier.clip(RoundedCornerShape(50)).background(if (secili) Renk.vurgu else e.kart2).border(1.dp, if (secili) Renk.vurgu else e.cizgi, RoundedCornerShape(50))
            .clickable(onClick = tikla).padding(horizontal = 14.dp, vertical = 8.dp)
    ) { Text(metin, color = if (secili) Color.White else e.yazi, fontSize = 13.5.sp, maxLines = 1, fontWeight = if (secili) FontWeight.SemiBold else FontWeight.Normal) }
}

@Composable
fun <T> CipSatiri(ogeler: List<T>, secili: T?, metin: (T) -> String, modifier: Modifier = Modifier, sec: (T) -> Unit) {
    LazyRow(modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(ogeler) { Cip(metin(it), it == secili) { sec(it) } }
    }
}

enum class RozetTur { NORMAL, YESIL, SARI, KIRMIZI, ATES }

@Composable
fun Rozet(metin: String, tur: RozetTur = RozetTur.NORMAL) {
    val e = LocalEk.current
    val (zemin, yazi) = when (tur) {
        RozetTur.YESIL -> Renk.yesil.copy(alpha = .16f) to Renk.yesil
        RozetTur.SARI -> Renk.sari.copy(alpha = .16f) to Renk.sari
        RozetTur.KIRMIZI -> Renk.kirmizi.copy(alpha = .15f) to Renk.kirmizi
        RozetTur.ATES -> Color.Transparent to Color.White
        RozetTur.NORMAL -> e.kart2 to e.yazi
    }
    Box(Modifier.clip(RoundedCornerShape(50)).let { if (tur == RozetTur.ATES) it.background(Renk.ates) else it.background(zemin) }.padding(horizontal = 8.dp, vertical = 2.dp)) {
        Text(metin, color = yazi, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun KatRozeti(kat: Double) {
    when {
        kat >= 2 -> Rozet("🔥 " + (if (kat >= 10) "${kat.toInt()}" else "%.1f".format(kat)) + "x", RozetTur.ATES)
        kat >= 1.2 -> Rozet("%.1fx".format(kat), RozetTur.YESIL)
        kat < 0.6 -> Rozet("%.1fx".format(kat), RozetTur.KIRMIZI)
        else -> Rozet("%.1fx".format(kat))
    }
}

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Etiketler(liste: List<String>, secili: Set<String> = emptySet(), uzunBas: ((String) -> Unit)? = null, tikla: ((String) -> Unit)? = null) {
    val e = LocalEk.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        liste.forEach { x ->
            val s = x in secili
            Box(
                Modifier.clip(RoundedCornerShape(8.dp)).background(if (s) Renk.vurgu.copy(alpha = .15f) else e.kart2)
                    .border(1.dp, if (s) Renk.vurgu else Color.Transparent, RoundedCornerShape(8.dp))
                    .let {
                        if (uzunBas != null) it.combinedClickable(onLongClick = { uzunBas(x) }, onClick = { tikla?.invoke(x) })
                        else if (tikla != null) it.clickable { tikla(x) } else it
                    }.padding(horizontal = 9.dp, vertical = 5.dp)
            ) { Text(x, fontSize = 13.sp) }
        }
    }
}

/* ---------- Puan halkası, çubuklar ---------- */
fun puanRengi(p: Int) = if (p >= 70) Renk.yesil else if (p >= 45) Renk.sari else Renk.kirmizi

@Composable
fun puanEtiketi(p: Int) = stringResource(if (p >= 80) R.string.p_cokIyi else if (p >= 60) R.string.p_iyi else if (p >= 40) R.string.p_orta else if (p >= 20) R.string.p_zayif else R.string.p_cokZayif)

@Composable
fun PuanHalkasi(puan: Int, alt: String, boyut: Dp = 92.dp, renk: Color = puanRengi(puan)) {
    val e = LocalEk.current
    Box(Modifier.size(boyut), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val k = 9.dp.toPx(); val s = Size(size.width - k, size.height - k); val o = Offset(k / 2, k / 2)
            drawArc(e.kart2, 0f, 360f, false, o, s, style = Stroke(k))
            drawArc(renk, -90f, 360f * puan.coerceIn(0, 100) / 100f, false, o, s, style = Stroke(k, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$puan", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
            Text(alt, fontSize = 10.5.sp, color = e.soluk)
        }
    }
}

@Composable
fun Cubuk(oran: Double, modifier: Modifier = Modifier, renk: Brush = Renk.gradyan) {
    Box(modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(LocalEk.current.kart2)) {
        Box(Modifier.fillMaxWidth(oran.coerceIn(0.01, 1.0).toFloat()).height(8.dp).clip(RoundedCornerShape(50)).background(renk))
    }
}

@Composable
fun YatayCubuk(etiket: String, oran: Double, deger: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(etiket, Modifier.width(96.dp), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Cubuk(oran, Modifier.weight(1f))
        Text(deger, Modifier.width(56.dp), fontSize = 12.sp, color = LocalEk.current.soluk, textAlign = TextAlign.End)
    }
}

@Composable
fun Madde(ok: Boolean, metin: String, ipucu: String = "") {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Top) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(if (ok) Renk.yesil.copy(.18f) else Renk.kirmizi.copy(.16f)), contentAlignment = Alignment.Center) {
            Icon(if (ok) Icons.Rounded.Check else Icons.Rounded.PriorityHigh, null, tint = if (ok) Renk.yesil else Renk.kirmizi, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(metin, fontSize = 13.5.sp)
            if (!ok && ipucu.isNotBlank()) Soluk(ipucu)
        }
    }
}

@Composable
fun Bilgi(metin: String, modifier: Modifier = Modifier, tikla: (() -> Unit)? = null) {
    Box(
        modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(14.dp)).background(Renk.vurgu.copy(alpha = .1f))
            .border(1.dp, Renk.vurgu.copy(alpha = .3f), RoundedCornerShape(14.dp)).let { if (tikla != null) it.clickable(onClick = tikla) else it }.padding(12.dp)
    ) { Text(metin, fontSize = 13.5.sp) }
}

/* ---------- Videolar ve kanallar ---------- */
@Composable
fun Kapak(adres: String, dikey: Boolean, modifier: Modifier = Modifier, ust: String? = null) {
    Box(modifier.width(if (dikey) 74.dp else 132.dp).aspectRatio(if (dikey) 9f / 16f else 16f / 9f).clip(RoundedCornerShape(10.dp)).background(LocalEk.current.kart2)) {
        AsyncImage(adres, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        if (ust != null) Text(ust, Modifier.align(Alignment.BottomEnd).padding(4.dp).clip(RoundedCornerShape(5.dp)).background(Color.Black.copy(.78f)).padding(horizontal = 5.dp, vertical = 1.dp),
            color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VideoSatir(v: Video, kanal: Boolean = true, kat: Boolean = true) {
    val g = LocalGezgin.current
    Row(Modifier.fillMaxWidth().clickable { g.git(Rota.video(v.id)) }.padding(vertical = 9.dp)) {
        Kapak(v.resim, v.kisa, ust = if (v.kisa) "Shorts" else Bicim.sure(v.sure))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(v.baslik, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Soluk((if (kanal) v.kanalAd + " · " else "") + Bicim.kisa(v.izl) + " " + stringResource(R.string.izlenme) + " · " + Bicim.goreli(v.yayin), maxSatir = 2)
            FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (kat) KatRozeti(v.kat)
                Rozet(Bicim.kisa(v.vph) + " " + stringResource(R.string.saatlik))
                v.kanalAbone?.let { Rozet(Bicim.kisa(it) + " " + stringResource(R.string.abone)) }
            }
        }
    }
}

@Composable
fun Avatar(adres: String, boyut: Dp = 44.dp) {
    AsyncImage(adres, null, Modifier.size(boyut).clip(CircleShape).background(LocalEk.current.kart2), contentScale = ContentScale.Crop)
}

/* ---------- Durumlar ---------- */
@Composable
fun Iskelet(yukseklik: Dp = 72.dp, adet: Int = 1) {
    val t = rememberInfiniteTransition(label = "i")
    val a by t.animateFloat(.35f, .8f, infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse), label = "a")
    repeat(adet) { Box(Modifier.fillMaxWidth().padding(vertical = 5.dp).height(yukseklik).clip(RoundedCornerShape(16.dp)).background(LocalEk.current.kart2.copy(alpha = a))) }
}

@Composable
fun BosDurum(simge: ImageVector, baslik: String, aciklama: String = "", aksiyon: @Composable (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(simge, null, Modifier.size(44.dp), tint = LocalEk.current.soluk2)
        Spacer(Modifier.height(8.dp))
        Text(baslik, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        if (aciklama.isNotBlank()) Soluk(aciklama, Modifier.padding(top = 4.dp), hiza = TextAlign.Center)
        if (aksiyon != null) { Spacer(Modifier.height(12.dp)); aksiyon() }
    }
}

@Composable
fun HataKutusu(e: Throwable, yeniden: (() -> Unit)? = null) {
    val c = LocalContext.current; val g = LocalGezgin.current
    val (mesgul, calistir) = rememberIs()
    Column(
        Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(14.dp)).background(Renk.kirmizi.copy(.1f))
            .border(1.dp, Renk.kirmizi.copy(.35f), RoundedCornerShape(14.dp)).padding(12.dp)
    ) {
        Text(hataMetni(c, e), fontSize = 14.sp)
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ayarGerekir(e)) AnaButon(stringResource(R.string.ayarlaraGit)) { g.git("ayarlar") }
            if (e is com.benim.kanalkocu.veri.ApiHata && e.kod == "yetki")
                AnaButon(stringResource(R.string.googleIleBaglan), mesgul = mesgul) { calistir { try { com.benim.kanalkocu.veri.Yetki.unut(); com.benim.kanalkocu.veri.Yetki.al(c, true); yeniden?.invoke() } catch (_: Exception) {} } }
            if (yeniden != null) IkinciButon(stringResource(R.string.yenidenDene), kucuk = true) { yeniden() }
        }
    }
}

/** Yükleme / hata / içerik durumunu yöneten kalıp */
sealed class Durum<out T> { data object Yukleniyor : Durum<Nothing>(); data class Hata(val e: Throwable) : Durum<Nothing>(); data class Tamam<T>(val veri: T) : Durum<T>() }

@Composable
fun <T> Yukle(vararg anahtar: Any?, iskelet: @Composable () -> Unit = { Iskelet(90.dp, 4) }, yukle: suspend () -> T, icerik: @Composable (T, () -> Unit) -> Unit) {
    var tur by remember { mutableIntStateOf(0) }
    var durum by remember(*anahtar) { mutableStateOf<Durum<T>>(Durum.Yukleniyor) }
    LaunchedEffect(*anahtar, tur, Yenileme.sayac) {
        if (durum !is Durum.Tamam<*>) durum = Durum.Yukleniyor
        durum = try { Durum.Tamam(yukle()) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { Durum.Hata(e) }
    }
    when (val d = durum) {
        is Durum.Yukleniyor -> iskelet()
        is Durum.Hata -> HataKutusu(d.e) { tur++ }
        is Durum.Tamam -> icerik(d.veri) { tur++ }
    }
}

/* ---------- Grafikler ---------- */
@Composable
fun CizgiGrafik(degerler: List<Double>, modifier: Modifier = Modifier, sol: String = "", sag: String = "") {
    if (degerler.isEmpty()) return
    val e = LocalEk.current
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(110.dp)) {
            val en = degerler.max(); val az = minOf(degerler.min(), 0.0); val ara = (en - az).takeIf { it > 0 } ?: 1.0
            val x = { i: Int -> if (degerler.size == 1) size.width / 2 else i * size.width / (degerler.size - 1) }
            val y = { v: Double -> (size.height - 6 - (v - az) / ara * (size.height - 16)).toFloat() }
            val yol = Path().apply { degerler.forEachIndexed { i, v -> if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v)) } }
            val alan = Path().apply { addPath(yol); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
            drawPath(alan, Brush.verticalGradient(listOf(Renk.vurgu.copy(alpha = .35f), Color.Transparent)))
            drawPath(yol, Renk.vurgu, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        }
        if (sol.isNotEmpty() || sag.isNotEmpty()) Row(Modifier.fillMaxWidth()) {
            Text(sol, fontSize = 10.sp, color = e.soluk2, modifier = Modifier.weight(1f)); Text(sag, fontSize = 10.sp, color = e.soluk2)
        }
    }
}

@Composable
fun CubukGrafik(degerler: List<Double>, vurgu: Set<Int> = emptySet(), acikVurgu: Set<Int> = emptySet(), yukseklik: Dp = 110.dp, etiketAdim: Int = 3) {
    val e = LocalEk.current; val en = degerler.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    Column {
        Row(Modifier.fillMaxWidth().height(yukseklik), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            degerler.forEachIndexed { i, d ->
                Box(Modifier.weight(1f).fillMaxHeight((d / en).toFloat().coerceAtLeast(.02f)).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .let { m -> if (i in vurgu) m.background(Brush.verticalGradient(listOf(Renk.vurgu2, Renk.vurgu))) else if (i in acikVurgu) m.background(Renk.vurgu.copy(.45f)) else m.background(e.kart2) })
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            degerler.indices.forEach { i -> Text(if (i % etiketAdim == 0) "$i" else "", Modifier.weight(1f), fontSize = 9.sp, color = e.soluk2, textAlign = TextAlign.Center) }
        }
    }
}


fun CoroutineScope.yut(is_: suspend () -> Unit) = launch { try { is_() } catch (_: Exception) {} }

/* ---------- Yeni tasarım bileşenleri ---------- */

/** Hap şeklinde sekme seçici */
@Composable
fun Sekmeler(liste: List<String>, secili: Int, modifier: Modifier = Modifier, sec: (Int) -> Unit) {
    val e = LocalEk.current
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(16.dp)).background(e.kart2).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        liste.forEachIndexed { i, ad ->
            val s = i == secili
            Box(
                Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).let { if (s) it.background(Renk.gradyan) else it }.clickable { sec(i) }.padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) { Text(ad, color = if (s) Color.White else e.soluk, fontWeight = if (s) FontWeight.Bold else FontWeight.Medium, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center) }
        }
    }
}

/** Numaralı adım göstergesi (yükleme sihirbazı) */
@Composable
fun Adimlar(adlar: List<String>, simdiki: Int) {
    val e = LocalEk.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            adlar.forEachIndexed { i, _ ->
                val tamam = i < simdiki; val aktif = i == simdiki
                Box(
                    Modifier.size(30.dp).clip(CircleShape).let { if (tamam || aktif) it.background(Renk.gradyan) else it.background(e.kart2).border(1.dp, e.cizgi, CircleShape) },
                    contentAlignment = Alignment.Center
                ) {
                    if (tamam) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(17.dp))
                    else Text("${i + 1}", color = if (aktif) Color.White else e.soluk, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                if (i < adlar.lastIndex) Box(Modifier.weight(1f).height(2.dp).padding(horizontal = 4.dp).background(if (i < simdiki) Renk.vurgu else e.cizgi))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            adlar.forEachIndexed { i, ad ->
                Text(ad, Modifier.weight(1f), fontSize = 11.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = if (i <= simdiki) e.yazi else e.soluk, fontWeight = if (i == simdiki) FontWeight.Bold else FontWeight.Normal,
                    textAlign = when (i) { 0 -> TextAlign.Start; adlar.lastIndex -> TextAlign.End; else -> TextAlign.Center })
            }
        }
    }
}

/** Küçük eğilim çizgisi (dolgulu) */
@Composable
fun MiniGrafik(degerler: List<Double>, modifier: Modifier = Modifier, renk: Color = Renk.vurgu) {
    if (degerler.size < 2) return
    Canvas(modifier) {
        val mn = degerler.min(); val mx = degerler.max(); val ar = (mx - mn).takeIf { it > 0 } ?: 1.0
        val n = degerler.size
        val pt = degerler.mapIndexed { i, v -> Offset(size.width * i / (n - 1), (size.height * (1 - (v - mn) / ar)).toFloat() * .85f + size.height * .08f) }
        val cizgi = Path().apply { moveTo(pt[0].x, pt[0].y); pt.drop(1).forEach { lineTo(it.x, it.y) } }
        val dolgu = Path().apply { addPath(cizgi); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
        drawPath(dolgu, Brush.verticalGradient(listOf(renk.copy(alpha = .35f), Color.Transparent)))
        drawPath(cizgi, renk, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

/** Platform simgesi (YouTube / Instagram / TikTok) */
@Composable
fun PlatformRozeti(platform: String, boyut: Dp = 18.dp) {
    val m = Modifier.size(boyut).clip(CircleShape)
    Box(
        when (platform) { "ig" -> m.background(Renk.instagram); "tt" -> m.background(Renk.tiktok).border(1.dp, Color(0xFF25F4EE), CircleShape); else -> m.background(Renk.youtube) },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            when (platform) { "ig" -> Icons.Rounded.CameraAlt; "tt" -> Icons.Rounded.MusicNote; else -> Icons.Rounded.PlayArrow },
            null, tint = Color.White, modifier = Modifier.size(boyut * .64f)
        )
    }
}

fun platformAdi(p: String) = when (p) { "ig" -> "Instagram"; "tt" -> "TikTok"; else -> "YouTube" }

/** Hesap resmi + köşede platform simgesi; resim yoksa baş harf */
@Composable
fun HesapAvatar(h: com.benim.kanalkocu.veri.Hesap?, boyut: Dp = 44.dp) {
    val e = LocalEk.current
    Box(Modifier.size(boyut + 4.dp)) {
        Box(Modifier.size(boyut).clip(CircleShape).background(Renk.gradyan), contentAlignment = Alignment.Center) {
            Text((h?.ad?.firstOrNull() ?: 'K').uppercase(), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (boyut.value * .42f).sp)
            if (!h?.resim.isNullOrBlank()) AsyncImage(h!!.resim, null, Modifier.fillMaxSize().clip(CircleShape), contentScale = ContentScale.Crop)
        }
        if (h != null) Box(Modifier.align(Alignment.BottomEnd).clip(CircleShape).background(e.zemin).padding(2.dp)) { PlatformRozeti(h.platform, (boyut.value * .38f).coerceAtLeast(14f).dp) }
    }
}

/** Uygulama logosu (kod ile çizilir) */
@Composable
fun Logo(boyut: Dp = 34.dp) {
    Box(Modifier.size(boyut).clip(RoundedCornerShape(boyut * .3f)).background(Brush.linearGradient(listOf(Color(0xFF7C4DFF), Color(0xFFE546C8)))), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(boyut * .5f)) {
            val p = Path().apply { moveTo(size.width * .18f, size.height * .08f); lineTo(size.width * .95f, size.height * .5f); lineTo(size.width * .18f, size.height * .92f); close() }
            drawPath(p, Color.White)
        }
    }
}

/** Araç listesi satırı: renkli simge karesi, ad, açıklama, ok */
@Composable
fun AracSatiri(simge: ImageVector, renk: Color, ad: String, alt: String, modifier: Modifier = Modifier, yeni: Boolean = false, tikla: () -> Unit) {
    val e = LocalEk.current
    Row(
        modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(e.kart).border(1.dp, e.cizgi, RoundedCornerShape(18.dp))
            .clickable(onClick = tikla).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(renk, renk.copy(alpha = .7f)))), contentAlignment = Alignment.Center) {
            Icon(simge, null, tint = Color.White, modifier = Modifier.size(25.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ad, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                if (yeni) { Spacer(Modifier.width(6.dp)); Rozet(stringResource(R.string.yeniRozet), RozetTur.ATES) }
            }
            Soluk(alt, maxSatir = 2)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = e.soluk)
    }
}
