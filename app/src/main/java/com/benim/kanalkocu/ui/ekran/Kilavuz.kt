package com.benim.kanalkocu.ui.ekran

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.BuildConfig
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Dil

/** Kullanım kılavuzu: ilk açılışta bir kez gösterilir, Ayarlar'dan tekrar açılabilir */
@Composable
fun KilavuzEkrani() {
    val g = LocalGezgin.current
    val e = LocalEk.current
    data class Bolum(val simge: ImageVector, val renk: Color, val baslik: Int, val metin: Int)
    val l = listOf(
        Bolum(Icons.Rounded.SwitchAccount, Renk.vurgu, R.string.kv1b, R.string.kv1),
        Bolum(Icons.Rounded.Dashboard, Renk.mavi, R.string.kv2b, R.string.kv2),
        Bolum(Icons.Rounded.Search, Renk.turkuaz, R.string.kv3b, R.string.kv3),
        Bolum(Icons.Rounded.Groups, Renk.yesil, R.string.kv4b, R.string.kv4),
        Bolum(Icons.Rounded.Lightbulb, Renk.sari, R.string.kv5b, R.string.kv5),
        Bolum(Icons.Rounded.Upload, Renk.vurgu2, R.string.kv6b, R.string.kv6),
        Bolum(Icons.Rounded.Share, Renk.turuncu, R.string.kv7b, R.string.kv7),
        Bolum(Icons.Rounded.Brush, Renk.pembe, R.string.kv8b, R.string.kv8),
        Bolum(Icons.Rounded.AutoAwesome, Renk.pembe, R.string.kv9b, R.string.kv9),
        Bolum(Icons.Rounded.Key, Renk.sari, R.string.kv10b, R.string.kv10),
        Bolum(Icons.Rounded.Refresh, Renk.mavi, R.string.kv11b, R.string.kv11)
    )
    var acik by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(22.dp)).background(Renk.gradyan).padding(18.dp)) {
        Column {
            Icon(Icons.Rounded.MenuBook, null, tint = Color.White, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.kilavuz), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
            Text(stringResource(R.string.kilavuzA), color = Color.White.copy(alpha = .9f), fontSize = 14.sp)
        }
    }
    l.forEachIndexed { i, b ->
        Column(
            Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(18.dp)).background(e.kart)
                .border(1.dp, if (acik == i) b.renk.copy(alpha = .6f) else e.cizgi, RoundedCornerShape(18.dp)).clickable { acik = if (acik == i) -1 else i }.padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(b.renk.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Icon(b.simge, null, tint = b.renk, modifier = Modifier.size(22.dp)) }
                Spacer(Modifier.width(12.dp))
                Text("${i + 1}. " + stringResource(b.baslik), Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                Icon(if (acik == i) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = e.soluk)
            }
            AnimatedVisibility(acik == i) { Text(stringResource(b.metin), Modifier.padding(top = 10.dp), fontSize = 14.sp, lineHeight = 21.sp) }
        }
    }
    Spacer(Modifier.height(8.dp))
    AnaButon(stringResource(R.string.kilavuzBasla), Modifier.fillMaxWidth(), Icons.Rounded.RocketLaunch) {
        if (!Ayar.hazir() && !Ayar.b("kurulumAcildi")) { Ayar.bKoy("kurulumAcildi", true); g.geri(); g.git("kurulum") } else g.geri()
    }
}

/** Geri bildirim e-postası (sürüm ve cihaz bilgisiyle) */
fun geriBildirimGonder(c: android.content.Context) {
    val govde = "\n\n—\nKanal Koçu " + BuildConfig.VERSION_NAME + "\n" + Build.MANUFACTURER + " " + Build.MODEL + " · Android " + Build.VERSION.RELEASE + " · " + Dil.kod()
    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).putExtra(Intent.EXTRA_EMAIL, arrayOf("matali.truz@gmail.com"))
        .putExtra(Intent.EXTRA_SUBJECT, "Kanal Koçu – " + c.getString(R.string.geriBildirim)).putExtra(Intent.EXTRA_TEXT, govde)
    try { c.startActivity(i) } catch (_: Exception) { disariAc(c, "mailto:matali.truz@gmail.com") }
}

/** Ayarlar: yardım ve destek kartı */
@Composable
fun YardimKarti() {
    val c = LocalContext.current; val g = LocalGezgin.current
    var ret by remember { mutableStateOf(false) }
    Kart {
        KartBaslik(stringResource(R.string.yardim), Icons.Rounded.SupportAgent)
        @Composable fun Satir(simge: ImageVector, ad: Int, alt: Int, tikla: () -> Unit) = Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = tikla).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(simge, null, tint = Renk.vurgu, modifier = Modifier.size(22.dp)); Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) { Text(stringResource(ad), fontWeight = FontWeight.SemiBold); Soluk(stringResource(alt)) }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = LocalEk.current.soluk)
        }
        Satir(Icons.Rounded.MenuBook, R.string.kilavuz, R.string.kilavuzK) { g.git("kilavuz") }
        Satir(Icons.Rounded.Feedback, R.string.geriBildirim, R.string.geriBildirimA) { geriBildirimGonder(c) }
        Satir(Icons.Rounded.Gavel, R.string.sorumlulukReddi, R.string.sorumlulukA) { ret = true }
        Satir(Icons.Rounded.PrivacyTip, R.string.gizlilikPolitikasi, R.string.gizlilikPolitikasiA) { disariAc(c, "https://aliyuksekal.github.io/kanal-kocu/gizlilik.html") }
        Satir(Icons.Rounded.Description, R.string.kullanimKosullari, R.string.kullanimKosullariA) { disariAc(c, "https://aliyuksekal.github.io/kanal-kocu/kosullar.html") }
    }
    if (ret) AltSayfa({ ret = false }) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.Gavel, null, tint = Renk.vurgu); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.sorumlulukReddi), fontWeight = FontWeight.Bold, fontSize = 19.sp) }
        Text(stringResource(R.string.sorumlulukMetni), Modifier.padding(vertical = 12.dp), fontSize = 14.sp, lineHeight = 21.sp)
        AnaButon(stringResource(R.string.anladim), Modifier.fillMaxWidth()) { ret = false }
    }
}
