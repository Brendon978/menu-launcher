package com.brendon978.menulauncher.ui

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.brendon978.menulauncher.R
import com.brendon978.menulauncher.settings.IconStyle
import com.brendon978.menulauncher.settings.LauncherFont

private val INTER = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)
private val MANROPE = FontFamily(
    Font(R.font.manrope_light, FontWeight.Light),
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
)
private val SPACE_GROTESK = FontFamily(
    Font(R.font.space_grotesk_light, FontWeight.Light),
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
)
private val PLAYFAIR = FontFamily(
    Font(R.font.playfair_display_regular, FontWeight.Normal),
    Font(R.font.playfair_display_semibold, FontWeight.SemiBold),
)
private val DM_SERIF = FontFamily(Font(R.font.dm_serif_display_regular, FontWeight.Normal))
private val CORMORANT = FontFamily(
    Font(R.font.cormorant_garamond_light, FontWeight.Light),
    Font(R.font.cormorant_garamond_medium, FontWeight.Medium),
)
private val ORBITRON = FontFamily(
    Font(R.font.orbitron_regular, FontWeight.Normal),
    Font(R.font.orbitron_bold, FontWeight.Bold),
)
private val RAJDHANI = FontFamily(
    Font(R.font.rajdhani_regular, FontWeight.Normal),
    Font(R.font.rajdhani_medium, FontWeight.Medium),
    Font(R.font.rajdhani_semibold, FontWeight.SemiBold),
)
private val JETBRAINS_MONO = FontFamily(
    Font(R.font.jetbrains_mono_light, FontWeight.Light),
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
)
private val PRESS_START = FontFamily(Font(R.font.press_start_2p_regular, FontWeight.Normal))
private val COMFORTAA = FontFamily(
    Font(R.font.comfortaa_light, FontWeight.Light),
    Font(R.font.comfortaa_regular, FontWeight.Normal),
    Font(R.font.comfortaa_bold, FontWeight.Bold),
)
private val BEBAS_NEUE = FontFamily(Font(R.font.bebas_neue_regular, FontWeight.Normal))
private val MONOTON = FontFamily(Font(R.font.monoton_regular, FontWeight.Normal))

/** A família de cada fonte embutida. */
val LauncherFont.family: FontFamily
    get() = when (this) {
        LauncherFont.INTER -> INTER
        LauncherFont.MANROPE -> MANROPE
        LauncherFont.SPACE_GROTESK -> SPACE_GROTESK
        LauncherFont.PLAYFAIR -> PLAYFAIR
        LauncherFont.DM_SERIF -> DM_SERIF
        LauncherFont.CORMORANT -> CORMORANT
        LauncherFont.ORBITRON -> ORBITRON
        LauncherFont.RAJDHANI -> RAJDHANI
        LauncherFont.JETBRAINS_MONO -> JETBRAINS_MONO
        LauncherFont.PRESS_START -> PRESS_START
        LauncherFont.COMFORTAA -> COMFORTAA
        LauncherFont.BEBAS_NEUE -> BEBAS_NEUE
        LauncherFont.MONOTON -> MONOTON
    }

/** Fonte escolhida para o relógio (null = a do estilo). Os Ajustes trocam para mostrar a prévia. */
val LocalClockFont = staticCompositionLocalOf<LauncherFont?> { null }

/** Estilo dos ícones dos apps, valendo para todos os layouts e a busca. */
val LocalIconStyle = staticCompositionLocalOf { IconStyle.OUTLINE }

/** Tipografia do launcher com a fonte do app em todos os estilos (null = a do sistema). */
fun launcherTypography(font: LauncherFont?): Typography {
    val base = Typography()
    val family = font?.family ?: return base
    fun TextStyle.f() = copy(fontFamily = family)
    return base.copy(
        displayLarge = base.displayLarge.f(), displayMedium = base.displayMedium.f(), displaySmall = base.displaySmall.f(),
        headlineLarge = base.headlineLarge.f(), headlineMedium = base.headlineMedium.f(), headlineSmall = base.headlineSmall.f(),
        titleLarge = base.titleLarge.f(), titleMedium = base.titleMedium.f(), titleSmall = base.titleSmall.f(),
        bodyLarge = base.bodyLarge.f(), bodyMedium = base.bodyMedium.f(), bodySmall = base.bodySmall.f(),
        labelLarge = base.labelLarge.f(), labelMedium = base.labelMedium.f(), labelSmall = base.labelSmall.f(),
    )
}
