package com.benim.kanalkocu.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.benim.kanalkocu.R
import com.benim.kanalkocu.Telefon
import com.benim.kanalkocu.ui.ekran.*
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Hesaplar
import com.benim.kanalkocu.veri.YT
import kotlinx.coroutines.launch

private data class Sekme(val rota: String, val ad: Int, val simge: androidx.compose.ui.graphics.vector.ImageVector, val sosyalAd: Int = ad)

private val SEKMELER = listOf(
    Sekme("panel", R.string.panelKisa, Icons.Rounded.Dashboard),
    Sekme("kelime", R.string.kelimeKisa, Icons.Rounded.Search, R.string.hashtagKisa),
    Sekme("nis", R.string.nisKisa, Icons.Rounded.Explore),
    Sekme("rakipler", R.string.rakipler, Icons.Rounded.Groups),
    Sekme("fikirler", R.string.fikirler, Icons.Rounded.Lightbulb),
    Sekme("araclar", R.string.araclar, Icons.Rounded.Build)
)

/** Her ekranın başlığı */
@Composable
private fun baslik(rota: String?, girdi: NavBackStackEntry?): String = when (rota?.substringBefore("/")?.substringBefore("?")) {
    "panel", null -> stringResource(R.string.uyg_ad)
    "kelime" -> stringResource(if (Hesaplar.platform == "yt") R.string.kelimeArastirma else R.string.hashtagArastirma)
    "kelimeAnaliz" -> girdi?.arguments?.getString("k") ?: ""
    "rakipler" -> stringResource(R.string.rakipler)
    "nis" -> stringResource(R.string.nisBulucu)
    "fikirler" -> stringResource(R.string.fikirler)
    "araclar" -> stringResource(R.string.araclar)
    "video", "videoAnaliz" -> stringResource(R.string.videoAnaliz)
    "kanal" -> stringResource(R.string.kanal)
    "seo" -> stringResource(R.string.seoStudyo)
    "kapak" -> stringResource(R.string.kapakTesti)
    "senaryo" -> stringResource(R.string.senaryo)
    "yorumlar" -> stringResource(R.string.yorumlar)
    "saat" -> stringResource(R.string.enIyiSaat)
    "denetim" -> stringResource(R.string.kanalDenetimi)
    "koc" -> stringResource(R.string.aiKoc)
    "defter" -> stringResource(R.string.fikirDefteri)
    "ayarlar" -> stringResource(R.string.ayarlar)
    "kurulum" -> stringResource(R.string.kurulum)
    "googleBagla" -> stringResource(R.string.googleBagla)
    "yukle" -> stringResource(R.string.yukle)
    "hesapEkle" -> stringResource(R.string.hesapEkle)
    "sosyalBagla" -> stringResource(R.string.verileriBagla)
    "paylas" -> stringResource(R.string.videoPaylasHazirla)
    "trend" -> stringResource(R.string.viralTrend)
    "kapakUret" -> stringResource(R.string.kapakUretici)
    "kilavuz" -> stringResource(R.string.kilavuz)
    else -> ""
}

@Composable
fun UygulamaKoku() {
    val nav = rememberNavController()
    val girdi by nav.currentBackStackEntryAsState()
    val rota = girdi?.destination?.route
    val ustSekme = SEKMELER.any { it.rota == rota } || rota == null
    val snack = remember { SnackbarHostState() }
    val kapsam = rememberCoroutineScope()
    val c = LocalContext.current
    Ayar.surum

    val gezgin = remember(nav) {
        Gezgin(
            git = { r -> try { nav.navigate(r) { launchSingleTop = true } } catch (_: Exception) {} },
            geri = { try { nav.popBackStack() } catch (_: Exception) {} },
            sekme = { r -> try { nav.navigate(r) { popUpTo(nav.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } } catch (_: Exception) {} }
        )
    }
    val bildir: (String) -> Unit = { m -> kapsam.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(m) } }
    var hesapSayfasi by remember { mutableStateOf(false) }
    var paylasilanDosya by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { Hesaplar.esitle() }

    // Bildirim / paylaşım ile gelen hedef ekran
    val hedef by Telefon.hedef
    LaunchedEffect(hedef, girdi != null) {
        if (girdi == null) return@LaunchedEffect
        val h = hedef ?: return@LaunchedEffect
        Telefon.hedef.value = null
        // Uzun süren işler (TikTok kodu, kanal arama) ekran yeniden çizilince iptal olmasın
        kapsam.launch { when {
            h.startsWith("video:") -> gezgin.git(Rota.video(h.removePrefix("video:")))
            h.startsWith("paylas:") -> {
                val m = h.removePrefix("paylas:")
                val id = YT.videoIdBul(m)
                if (id != null) gezgin.git(Rota.video(id))
                else if (Regex("youtube\\.com/(@|channel/)").containsMatchIn(m)) try { gezgin.git(Rota.kanal(YT.kanalBul(m).id)) } catch (_: Exception) {}
                else gezgin.git("koc?m=" + Rota.k(m))
            }
            h.startsWith("dosya:") -> paylasilanDosya = h.removePrefix("dosya:")
            h.startsWith("tiktok:") -> {
                val p = h.removePrefix("tiktok:").split("|")
                bildir(c.getString(R.string.baglaniyor))
                bildir(tiktokDonusu(c, p.getOrElse(0) { "" }, p.getOrElse(1) { "" }, p.getOrElse(2) { "" }))
                gezgin.sekme("panel")
            }
            h == "panel" -> gezgin.sekme("panel")
            h == "nis" -> gezgin.sekme("nis")
        } }
    }

    CompositionLocalProvider(LocalGezgin provides gezgin, LocalBildir provides bildir) {
        if (!Ayar.tanitimGoruldu) { Tanitim { Ayar.tanitimGoruldu = true }; return@CompositionLocalProvider }
        val e = LocalEk.current
        Scaffold(
            containerColor = e.zemin,
            contentWindowInsets = WindowInsets(0),
            snackbarHost = { SnackbarHost(snack) },
            topBar = {
                Row(Modifier.fillMaxWidth().background(e.zemin).statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (!ustSekme) { SimgeButon(Icons.AutoMirrored.Rounded.ArrowBack) { nav.popBackStack() }; Spacer(Modifier.width(10.dp)) }
                    if (rota == "panel" || rota == null) Box(Modifier.weight(1f)) { HesapDugmesi { hesapSayfasi = true } }
                    else {
                        if (ustSekme) { Box(Modifier.clip(androidx.compose.foundation.shape.CircleShape).clickable { hesapSayfasi = true }) { HesapAvatar(Hesaplar.aktif(), 32.dp) }; Spacer(Modifier.width(10.dp)) }
                        Text(baslik(rota, girdi), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SimgeButon(if (e.koyu) Icons.Rounded.LightMode else Icons.Rounded.DarkMode) { Ayar.tema = if (e.koyu) "acik" else "koyu" }
                    Spacer(Modifier.width(8.dp))
                    SimgeButon(Icons.Rounded.Settings) { gezgin.git("ayarlar") }
                }
            },
            bottomBar = {
                if (ustSekme) NavigationBar(containerColor = e.kart, tonalElevation = 0.dp) {
                    SEKMELER.forEach { s ->
                        NavigationBarItem(
                            selected = rota == s.rota || (rota == null && s.rota == "panel"),
                            onClick = { gezgin.sekme(s.rota) },
                            icon = { Icon(s.simge, null) },
                            label = { Text(stringResource(if (Hesaplar.platform == "yt") s.ad else s.sosyalAd), fontSize = 11.sp, maxLines = 1, fontWeight = FontWeight.Medium) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Renk.vurgu, selectedTextColor = e.yazi, indicatorColor = Renk.vurgu.copy(alpha = .14f), unselectedIconColor = e.soluk, unselectedTextColor = e.soluk)
                        )
                    }
                }
            }
        ) { ic ->
            NavHost(
                nav, "panel", Modifier.fillMaxSize().padding(ic),
                enterTransition = { slideInHorizontally { it / 6 } + fadeIn() }, exitTransition = { fadeOut() },
                popEnterTransition = { fadeIn() }, popExitTransition = { slideOutHorizontally { it / 6 } + fadeOut() }
            ) {
                composable("panel") {
                    LaunchedEffect(Unit) {
                        if (!Ayar.b("kilavuzGoruldu")) { Ayar.bKoy("kilavuzGoruldu", true); gezgin.git("kilavuz") }
                        else if (!Ayar.hazir() && !Ayar.b("kurulumAcildi")) { Ayar.bKoy("kurulumAcildi", true); gezgin.git("kurulum") }
                    }
                    Sayfa(true) { if (Hesaplar.platform == "yt") PanelEkrani() else SosyalPanel() }
                }
                composable("kelime") { Sayfa(true) { if (Hesaplar.platform == "yt") KelimeEkrani() else HashtagEkrani() } }
                composable("nis") { Sayfa(true) { NisEkrani() } }
                composable("rakipler") { Sayfa(true) { if (Hesaplar.platform == "yt") RakiplerEkrani() else SosyalRakipler() } }
                composable("fikirler") { Sayfa(true) { if (Hesaplar.platform == "yt") FikirlerEkrani() else SosyalFikirler() } }
                composable("araclar") { Sayfa { AraclarEkrani() } }
                composable("kelimeAnaliz/{k}", listOf(navArgument("k") { type = NavType.StringType })) { Sayfa(true) { KelimeAnalizEkrani(it.arguments?.getString("k") ?: "") } }
                composable("video/{id}") { Sayfa(true) { VideoEkrani(it.arguments?.getString("id") ?: "") } }
                composable("videoAnaliz") { Sayfa { VideoAnalizGiris() } }
                composable("kanal/{id}") { Sayfa(true) { KanalEkrani(it.arguments?.getString("id") ?: "") } }
                composable("seo?p={p}", listOf(navArgument("p") { defaultValue = "" })) { Sayfa { SeoEkrani(it.arguments?.getString("p") ?: "") } }
                composable("kapak") { Sayfa { KapakEkrani() } }
                composable("senaryo?k={k}", listOf(navArgument("k") { defaultValue = "" })) { Sayfa { SenaryoEkrani(it.arguments?.getString("k") ?: "") } }
                composable("yorumlar?v={v}", listOf(navArgument("v") { defaultValue = "" })) { Sayfa { YorumlarEkrani(it.arguments?.getString("v") ?: "") } }
                composable("saat") { Sayfa { SaatEkrani() } }
                composable("denetim") { Sayfa { DenetimEkrani() } }
                composable("koc?ek={ek}&m={m}", listOf(navArgument("ek") { defaultValue = "" }, navArgument("m") { defaultValue = "" })) { KocEkrani(it.arguments?.getString("ek") ?: "", it.arguments?.getString("m") ?: "") }
                composable("hesapEkle") { Sayfa { HesapEkleEkrani() } }
                composable("sosyalBagla/{p}?g={g}&m={m}", listOf(navArgument("g") { defaultValue = "" }, navArgument("m") { defaultValue = "" })) {
                    Sayfa { SosyalBaglaEkrani(it.arguments?.getString("p") ?: "ig", it.arguments?.getString("g") ?: "", it.arguments?.getString("m") == "1") }
                }
                composable("paylas?u={u}&p={p}", listOf(navArgument("u") { defaultValue = "" }, navArgument("p") { defaultValue = "" })) { Sayfa { PaylasEkrani(it.arguments?.getString("u") ?: "", it.arguments?.getString("p") ?: "") } }
                composable("trend") { Sayfa { TrendEkrani() } }
                composable("kilavuz") { Sayfa { KilavuzEkrani() } }
                composable("kapakUret") { Sayfa { KapakUretEkrani() } }
                composable("defter") { Sayfa { DefterEkrani() } }
                composable("ayarlar") { Sayfa { AyarlarEkrani() } }
                composable("kurulum") { Sayfa { KurulumEkrani() } }
                composable("googleBagla") { Sayfa { GoogleBaglaEkrani() } }
                composable("yukle") { Sayfa { YukleEkrani() } }
            }
        }
        if (hesapSayfasi) HesapSayfasi { hesapSayfasi = false }
        paylasilanDosya?.let { d ->
            val video = d.startsWith("video")
            AltSayfa({ paylasilanDosya = null }) {
                Text(stringResource(R.string.paylasilanNeYapilsin), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(10.dp))
                AnaButon(stringResource(R.string.aiKocaSor), Modifier.fillMaxWidth(), Icons.Rounded.AutoAwesome) { paylasilanDosya = null; gezgin.git("koc?ek=" + Rota.k(d)) }
                if (video) {
                    Spacer(Modifier.height(8.dp))
                    IkinciButon(stringResource(R.string.reelsTiktokHazirla), Modifier.fillMaxWidth(), Icons.Rounded.Upload) { paylasilanDosya = null; gezgin.git("paylas?u=" + Rota.k(d.substringAfter("|"))) }
                }
            }
        }
    }
}

/** Kaydırılabilir sayfa: kenar boşlukları, gezinme çubuğu ve klavye boşluğu, geniş ekranda ortalı */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun Sayfa(yenile: Boolean = false, icerik: @Composable ColumnScope.() -> Unit) {
    var yenileniyor by remember { mutableStateOf(false) }
    val k = rememberCoroutineScope()
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(yenileniyor, {
        if (yenile) k.launch { yenileniyor = true; com.benim.kanalkocu.veri.Onbellek.temizle(); Yenileme.sayac++; kotlinx.coroutines.delay(1200); yenileniyor = false }
    }, Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.fillMaxSize().widthIn(max = 860.dp).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            icerik()
            Spacer(Modifier.height(24.dp))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}
