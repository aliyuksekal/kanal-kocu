package com.benim.kanalkocu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.benim.kanalkocu.ui.*
import com.benim.kanalkocu.ui.ekran.*
import com.benim.kanalkocu.veri.Ayar
import com.benim.kanalkocu.veri.Onbellek
import com.benim.kanalkocu.veri.YT
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.rounded.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.asImageBitmap
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class EkranTesti {
    @get:Rule val p = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5.copy(screenHeight = 3600, softButtons = false), maxPercentDifference = 1.0, useDeviceResolution = true)

    @Before fun kur() { Ayar.baslat(p.context); Onbellek.baslat(p.context); YT.bag = p.context; Ayar.tanitimGoruldu = true }

    private fun cek(icerik: @Composable () -> Unit) = p.snapshot { KanalTema { Box(androidx.compose.ui.Modifier.background(LocalEk.current.zemin)) { Sayfa { icerik() } } } }

    @Test fun araclar() = cek { AraclarEkrani() }
    @Test fun kurulum() = cek { KurulumEkrani() }
    @Test fun seo() = cek { SeoEkrani("what if") }
    @Test fun ayarlar() = cek { AyarlarEkrani() }
    @Test fun saat() = cek { SaatEkrani() }
    @Test fun tanitim() = p.snapshot { KanalTema { Tanitim {} } }
    @Test fun panelKurulum() = cek { PanelEkrani() }
    @Test fun acikTema() { Ayar.tema = "acik"; cek { AraclarEkrani() }; Ayar.tema = "koyu" }
    @Test fun bilesenler() = cek {
        val v = com.benim.kanalkocu.veri.Video("x", "What If the Earth Stopped Spinning for 1 Second?", "", "c", "Scale Lab", System.currentTimeMillis() - 5 * 3600_000L, 245000, 9000, 300, listOf("a"), 45, "", "en", false, "28").apply { kat = 3.4 }
        Kart { KartBaslik("Kart başlığı"); IstatIzgara({ m -> Istat("742", "abone", m) }, { m -> Istat("1,3 Mn", "toplam", m) }); VideoSatir(v) }
        Kart { androidx.compose.foundation.layout.Row { PuanHalkasi(78, "genel"); PuanHalkasi(34, "SEO") }; Madde(true, "Hedef kelime başlıkta"); Madde(false, "Açıklama kısa", "En az 25 kelime yaz") }
        Kart { CizgiGrafik(listOf(1.0, 3.0, 2.0, 5.0, 4.0, 8.0, 7.0, 9.0), sol = "10-30", sag = "11-26"); CubukGrafik((0..23).map { (it % 7 + 1).toDouble() }, setOf(20), setOf(21, 22)) }
        AnaButon("Video Yükle") {}; IkinciButon("Yeniden dene", kucuk = true) {}
        Bilgi("Bilgi kutusu metni burada")
    }

    @Test fun hesapEkle() = cek { HesapEkleEkrani() }
    @Test fun kilavuz() = cek { KilavuzEkrani() }
    @Test fun sablon() = cek { val b = com.benim.kanalkocu.veri.SablonKapak.ciz(null, "This Will Shock You", true, 0); androidx.compose.foundation.Image(b.asImageBitmap(), null) }
    @Test fun tiktokBagla() = cek { SosyalBaglaEkrani("tt", "Scale Lab", false) }
    @Test fun instagramPanel() = cek {
        com.benim.kanalkocu.veri.Hesaplar.elleEkle("ig", "scalelab", "Scale Lab")
        Ayar.aiAnahtar = "x"
        SosyalPanel()
    }
    @Test fun paylas() = cek { Ayar.aiAnahtar = "x"; Ayar.nesneKoy("paylasIsi", null); PaylasEkrani("", "tt") }
    @Test fun kapakUret() = cek { Ayar.aiAnahtar = "x"; KapakUretEkrani() }
    @Test fun yeniBilesenler() = cek {
        val h = com.benim.kanalkocu.veri.Hesap("a", "yt", "Scale Lab", "@ScaleLab")
        androidx.compose.foundation.layout.Row { HesapDugmesi {} }
        ProfilKarti(h, "Scale Lab", "@ScaleLab", listOf(1.0, 2.0, 1.5, 3.0, 2.8, 4.0, 5.5, 5.0, 7.0), {}) {
            IstatIzgara(
                { m -> Istat("1,24 Mn", "Abone", m, simge = androidx.compose.material.icons.Icons.Rounded.Groups, simgeRenk = Renk.vurgu) { Degisim(.042) } },
                { m -> Istat("287,6 Mn", "Toplam izlenme", m, simge = androidx.compose.material.icons.Icons.Rounded.Visibility, simgeRenk = Renk.mavi) },
                { m -> Istat("432", "Video", m, simge = androidx.compose.material.icons.Icons.Rounded.VideoLibrary, simgeRenk = Renk.kirmizi) },
                { m -> Istat("664,8 B", "Ortalama", m, simge = androidx.compose.material.icons.Icons.Rounded.Schedule, simgeRenk = Renk.pembe) }
            )
        }
        AnaButon("Video Yükle", androidx.compose.ui.Modifier.fillMaxWidth()) {}
        Adimlar(listOf("Seç", "Analiz", "Düzenle", "YouTube"), 1)
        Sekmeler(listOf("İlgili kelimeler", "Sorular", "En iyi videolar"), 0) {}
        AracSatiri(androidx.compose.material.icons.Icons.Rounded.Brush, Renk.pembe, "AI kapak üretici", "Yapay zekâ ile tıklatan kapak çiz", yeni = true) {}
        androidx.compose.foundation.layout.Row { PlatformRozeti("yt", 30.dp); PlatformRozeti("ig", 30.dp); PlatformRozeti("tt", 30.dp); HesapAvatar(h, 44.dp) }
    }
}
