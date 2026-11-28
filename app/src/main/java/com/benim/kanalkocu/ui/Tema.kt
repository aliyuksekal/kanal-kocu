package com.benim.kanalkocu.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.benim.kanalkocu.veri.Ayar

object Renk {
    val vurgu = Color(0xFF8B5CF6)
    val vurgu2 = Color(0xFFFF4F7B)
    val yesil = Color(0xFF22C55E)
    val sari = Color(0xFFF5B400)
    val kirmizi = Color(0xFFFF4D4F)
    val mavi = Color(0xFF3B82F6)
    val gradyan = Brush.horizontalGradient(listOf(Color(0xFF7C4DFF), Color(0xFFB04DF5), Color(0xFFE546C8)))
    val pembe = Color(0xFFE546C8)
    val turuncu = Color(0xFFF97316)
    val turkuaz = Color(0xFF06B6D4)
    /* Platform renkleri */
    val youtube = Color(0xFFFF0033)
    val instagram = Brush.linearGradient(listOf(Color(0xFFFEDA75), Color(0xFFFA7E1E), Color(0xFFD62976), Color(0xFF962FBF), Color(0xFF4F5BD5)))
    val tiktok = Color(0xFF111111)
    val ates = Brush.linearGradient(listOf(Color(0xFFFF7A18), Color(0xFFFF2D55)))
}

@Immutable
data class EkRenk(val zemin: Color, val kart: Color, val kart2: Color, val cizgi: Color, val yazi: Color, val soluk: Color, val soluk2: Color, val koyu: Boolean)

private val KoyuEk = EkRenk(Color(0xFF0D0C14), Color(0xFF16151F), Color(0xFF201F2C), Color(0xFF2C2A3B), Color(0xFFF2F2F5), Color(0xFF9D9DAB), Color(0xFF6D6D7A), true)
private val AmoledEk = EkRenk(Color(0xFF000000), Color(0xFF0E0E13), Color(0xFF18171F), Color(0xFF24232E), Color(0xFFF2F2F5), Color(0xFF9D9DAB), Color(0xFF6D6D7A), true)
private val AcikEk = EkRenk(Color(0xFFF6F6F9), Color(0xFFFFFFFF), Color(0xFFF0F0F5), Color(0xFFE3E3EA), Color(0xFF15151A), Color(0xFF5F5F6E), Color(0xFF8B8B98), false)

val LocalEk = staticCompositionLocalOf { KoyuEk }

@Composable
fun koyuMu(): Boolean { Ayar.surum; return when (Ayar.tema) { "acik" -> false; "sistem" -> isSystemInDarkTheme(); else -> true } }

@Composable
fun KanalTema(icerik: @Composable () -> Unit) {
    val koyu = koyuMu()
    val e = if (koyu) (if (Ayar.tema == "amoled") AmoledEk else KoyuEk) else AcikEk
    val renkler = if (koyu) darkColorScheme(
        primary = Renk.vurgu, onPrimary = Color.White, secondary = Renk.vurgu2, background = e.zemin, onBackground = e.yazi,
        surface = e.kart, onSurface = e.yazi, surfaceVariant = e.kart2, onSurfaceVariant = e.soluk, outline = e.cizgi, outlineVariant = e.cizgi,
        surfaceContainer = e.kart, surfaceContainerHigh = e.kart2, surfaceContainerLow = e.kart, error = Renk.kirmizi
    ) else lightColorScheme(
        primary = Renk.vurgu, onPrimary = Color.White, secondary = Renk.vurgu2, background = e.zemin, onBackground = e.yazi,
        surface = e.kart, onSurface = e.yazi, surfaceVariant = e.kart2, onSurfaceVariant = e.soluk, outline = e.cizgi, outlineVariant = e.cizgi,
        surfaceContainer = e.kart, surfaceContainerHigh = e.kart2, surfaceContainerLow = e.kart, error = Renk.kirmizi
    )
    val t = Typography()
    val yazi = t.copy(
        titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 21.sp, letterSpacing = (-0.2).sp),
        titleMedium = t.titleMedium.copy(fontWeight = FontWeight.Bold, fontSize = 16.5.sp),
        titleSmall = t.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp),
        bodyMedium = t.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
        bodySmall = t.bodySmall.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
        labelLarge = t.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
    )
    CompositionLocalProvider(LocalEk provides e, LocalContentColor provides e.yazi) {
        MaterialTheme(colorScheme = renkler, typography = yazi, content = icerik)
    }
}

val BuyukSayi = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp)
