package com.benim.kanalkocu.ui.ekran

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.R
import com.benim.kanalkocu.ui.Bicim
import com.benim.kanalkocu.ui.LocalBildir
import com.benim.kanalkocu.ui.LocalEk
import com.benim.kanalkocu.ui.Renk
import com.benim.kanalkocu.ui.SimgeButon
import com.benim.kanalkocu.ui.kopyala
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Puan
import com.benim.kanalkocu.veri.Video
import com.benim.kanalkocu.veri.YT
import kotlinx.coroutines.async

val BOLGELER = listOf("US", "GB", "DE", "FR", "ES", "IT", "CA", "AU", "IN", "TR", "GLOBAL")

@Composable
fun bolgeAdi(b: String) = if (b == "GLOBAL") "🌍 " + stringResource(R.string.global) else Bicim.bayrak(b) + " " + Bicim.ulke(b)

/** Ad ile metin kaynağı (puanlama maddeleri için) */
fun metin(c: Context, ad: String): String { val id = c.resources.getIdentifier(ad, "string", c.packageName); return if (id == 0) ad else c.getString(id) }

@Composable
fun Girdi(deger: String, degis: (String) -> Unit, modifier: Modifier = Modifier, ipucu: String = "", satir: Int = 1, ara: (() -> Unit)? = null) {
    val e = LocalEk.current
    OutlinedTextField(
        deger, degis, modifier.fillMaxWidth(), placeholder = { Text(ipucu, color = e.soluk2) }, singleLine = satir == 1, minLines = satir, maxLines = if (satir == 1) 1 else 12,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(imeAction = if (ara != null) ImeAction.Search else ImeAction.Default),
        keyboardActions = KeyboardActions(onSearch = { ara?.invoke() }),
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Renk.vurgu, unfocusedBorderColor = e.cizgi, focusedContainerColor = e.kart2, unfocusedContainerColor = e.kart2)
    )
}

@Composable
fun Etiket(metin: String) = Text(metin, Modifier.padding(top = 12.dp, bottom = 6.dp, start = 2.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = LocalEk.current.soluk)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AltSayfa(kapat: () -> Unit, icerik: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(kapat, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = LocalEk.current.kart) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp), content = icerik)
    }
}

/** Yapay zekâ çıktısı: kopyalanabilir, deftere eklenebilir liste */
@Composable
fun AiListe(baslik: String, liste: List<String>, defter: Boolean, kapat: () -> Unit, sec: ((String) -> Unit)? = null) {
    val c = LocalContext.current; val bildir = LocalBildir.current; val e = LocalEk.current
    AltSayfa(kapat) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Rounded.AutoAwesome, null, tint = Renk.vurgu, modifier = Modifier.size(20.dp)); Spacer(Modifier.size(8.dp)); Text(baslik, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        if (sec != null) Text(stringResource(R.string.dokunSec), color = e.soluk, fontSize = 12.5.sp)
        liste.forEach { x ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(e.kart2).let { if (sec != null) it.clickable { sec(x); kapat() } else it }.padding(10.dp), verticalAlignment = Alignment.Top) {
                Text(x, Modifier.weight(1f), fontSize = 14.sp)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SimgeButon(Icons.Rounded.ContentCopy) { kopyala(c, x.lines().first()); bildir(c.getString(R.string.kopyalandi)) }
                    if (defter) SimgeButon(Icons.Rounded.Book) { bildir(c.getString(if (Ayar.fikirEkle(x.lines().first(), "")) R.string.deftereEklendi else R.string.zatenDefterde)) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/* ---------- Paylaşılan hesaplar ---------- */
suspend fun patlayanlariBul(ttl: Int = 60): List<Video> {
    val hepsi = ArrayList<Video>()
    kotlinx.coroutines.coroutineScope {
        Ayar.rakipler.map { r -> async { try { Puan.aykiriIsaretle(YT.sonVideolar(r.y, 20, ttl)).filter { it.saat < 24 * 30 && it.kat >= 1.8 } } catch (_: Exception) { emptyList() } } }
            .forEach { hepsi.addAll(it.await()) }
    }
    hepsi.sortByDescending { it.kat }
    Ayar.nesneListesiKoy("sonPatlayanlar", hepsi.take(10).map { org.json.JSONObject().put("id", it.id).put("baslik", it.baslik).put("kat", it.kat) })
    return hepsi
}

/** En iyi saat: analiz ülke dağılımı (izleyicilere göre seçildiyse) ya da hedef ülkeler */
fun enIyiSaatHesapla(c: Context): Pair<Puan.Saat, String>? {
    val ud = Ayar.nesneListesi("ulkeDagilimi").map { it.optString("ulke") to it.optDouble("pay") }
    if (ud.isNotEmpty() && Ayar.saatKaynak == "izleyici") Puan.enIyiSaat(ud)?.let { return it to c.getString(R.string.saatKaynakAnaliz) }
    val b = Ayar.bolgeler.filter { it != "GLOBAL" }
    return Puan.enIyiSaat(b.map { it to (if (it == "US") 2.0 else 1.0) })?.let { it to c.getString(R.string.saatKaynakBolge, b.joinToString(", ")) }
}
