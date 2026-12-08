package com.brendon978.menulauncher.settingsui

import android.app.WallpaperManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.home.IconFrame
import com.brendon978.menulauncher.home.clock.ClockFace
import com.brendon978.menulauncher.home.horizontal
import com.brendon978.menulauncher.home.iconBoxSize
import com.brendon978.menulauncher.home.iconGlyphSize
import com.brendon978.menulauncher.home.rememberClockTime
import com.brendon978.menulauncher.settings.ClockAlignH
import com.brendon978.menulauncher.settings.HomeMode
import com.brendon978.menulauncher.settings.IconStyle
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.PanelSide
import com.brendon978.menulauncher.settings.effectiveClock
import com.brendon978.menulauncher.settings.effectiveClockAlignH
import com.brendon978.menulauncher.settings.effectiveClockFont
import com.brendon978.menulauncher.ui.Glyph
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.family
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** O fundo da prévia: a imagem do papel de parede, se o sistema deixar ler, ou as cores dele. */
private sealed interface PreviewBackdrop {
    data class Picture(val image: ImageBitmap) : PreviewBackdrop
    data class Tones(val colors: List<Color>) : PreviewBackdrop
}

private val DARK_TONES = listOf(Color(0xFF2A0C0C), Color(0xFF08070A))

/**
 * Lê o papel de parede sem pedir permissão: a imagem costuma ser negada (Android 13+ pede acesso a arquivos),
 * então cai nas cores que o sistema informa; sem elas, um gradiente escuro.
 */
@Composable
private fun rememberBackdrop(): PreviewBackdrop {
    val context = LocalContext.current
    val backdrop by produceState<PreviewBackdrop>(PreviewBackdrop.Tones(DARK_TONES)) {
        value = withContext(Dispatchers.IO) {
            val wm = WallpaperManager.getInstance(context)
            val picture = runCatching {
                @Suppress("MissingPermission")
                val d = wm.drawable ?: return@runCatching null
                val w = 480
                val h = (w * d.intrinsicHeight / d.intrinsicWidth.coerceAtLeast(1)).coerceIn(1, 1200)
                d.toBitmap(w, h).asImageBitmap()
            }.getOrNull()
            if (picture != null) return@withContext PreviewBackdrop.Picture(picture)
            val colors = runCatching { wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
            val tones = listOfNotNull(colors?.primaryColor, colors?.secondaryColor, colors?.tertiaryColor)
                .map { Color(it.toArgb()) }
            // escurece para o traço continuar legível, como na tela inicial à noite
            if (tones.isEmpty()) PreviewBackdrop.Tones(DARK_TONES)
            else PreviewBackdrop.Tones(tones.map { androidx.compose.ui.graphics.lerp(it, Color.Black, .55f) } + Color(0xFF08070A))
        }
    }
    return backdrop
}

/** A hora de agora, andando a cada segundo enquanto a prévia está na tela. */
@Composable
private fun rememberNow(): Long {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1_000)
            value = System.currentTimeMillis()
        }
    }
    return now
}

/**
 * Miniatura da tela inicial com o layout, o relógio, a cor, as fontes e o estilo de ícone de verdade.
 * Troca na hora quando qualquer um deles muda nos Ajustes.
 */
@Composable
fun HomeLivePreview(settings: LauncherSettings, color: Color, modifier: Modifier = Modifier, height: Dp = 132.dp, tag: String? = null) {
    val backdrop = rememberBackdrop()
    val time = rememberClockTime(rememberNow())
    val clock = settings.effectiveClock()
    val clockFont = settings.effectiveClockFont()
    val appFamily = settings.appFont?.family ?: FontFamily.Default
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(Shapes.l)
            .border(1.dp, Surfaces.border, Shapes.l),
    ) {
        when (backdrop) {
            is PreviewBackdrop.Picture -> {
                Image(backdrop.image, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f)))
            }
            is PreviewBackdrop.Tones -> Box(Modifier.fillMaxSize().background(Brush.linearGradient(backdrop.colors)))
        }
        val clockAt: @Composable (Boolean) -> Unit = { stacked ->
            ClockFace(time, clock, color, size = 20.sp, stacked = stacked, animate = true, font = clockFont)
        }
        when (settings.mode) {
            HomeMode.PANEL -> {
                val align = if (settings.panelSide == PanelSide.LEFT) Alignment.CenterStart else Alignment.CenterEnd
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(align)
                        .padding(10.dp)
                        .width(104.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF0D0D10).copy(alpha = settings.panelOpacity), Shapes.m)
                        .border(1.dp, Color.White.copy(alpha = .1f), Shapes.m)
                        .padding(8.dp),
                ) {
                    clockAt(true)
                    AppLines(settings.iconStyle, color, appFamily, count = 2, iconSize = 9.dp)
                }
            }
            HomeMode.ONE_HAND -> {
                Column(
                    horizontalAlignment = settings.effectiveClockAlignH().horizontal,
                    modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 30.dp, top = 12.dp),
                ) { clockAt(false) }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 10.dp)) {
                    AppLines(settings.iconStyle, color, appFamily, count = 2, iconSize = 10.dp)
                }
                LetterDots(color, Modifier.align(Alignment.CenterEnd).padding(end = 10.dp))
            }
            HomeMode.GRID -> {
                Column(
                    horizontalAlignment = settings.effectiveClockAlignH().horizontal,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                ) { clockAt(false) }
                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 14.dp),
                ) {
                    SAMPLE_GLYPHS.take(5).forEach { g -> SampleIcon(g, settings.iconStyle, color, 14.dp) }
                }
            }
            HomeMode.MINIMAL -> {
                val alignH = settings.effectiveClockAlignH()
                Column(
                    horizontalAlignment = alignH.horizontal,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    ClockFace(time, clock, color, size = 20.sp, centered = alignH == ClockAlignH.CENTER, animate = true, font = clockFont)
                }
                Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 10.dp)) {
                    SAMPLE_NAMES.take(2).forEach { Text(it, color = color, fontSize = 11.sp, fontFamily = appFamily, maxLines = 1) }
                }
            }
            HomeMode.CONSOLE -> {
                val mono = clockFont?.family ?: FontFamily.Monospace
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text("$ date", color = color.copy(alpha = .6f), fontSize = 10.sp, fontFamily = mono)
                    clockAt(false)
                    Spacer(Modifier.height(4.dp))
                    listOf("> telefone", "> camera", "$ _").forEach {
                        Text(it, color = color.copy(alpha = .85f), fontSize = 10.sp, fontFamily = mono, maxLines = 1)
                    }
                }
            }
        }
        val label = tag ?: "${settings.mode.label} · ${clock.label}"
        Text(
            label,
            color = Ink.primary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = .55f), androidx.compose.foundation.shape.RoundedCornerShape(50))
                .padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

private val SAMPLE_GLYPHS = listOf(Glyph.PERSON, Glyph.IMAGE, Glyph.GLOBE, Glyph.STAR, Glyph.GEAR)
private val SAMPLE_NAMES = listOf("Telefone", "Câmera", "Mensagens")

@Composable
private fun SampleIcon(glyph: Glyph, style: IconStyle, color: Color, size: Dp) {
    IconFrame(color, iconBoxSize(size, style), style) {
        Canvas(Modifier.size(iconGlyphSize(size, style) * .8f)) { glyph.draw(this, if (style == IconStyle.SOLID) Ink.onAccent else color) }
    }
}

/** Duas ou três linhas da lista: ícone no estilo escolhido e o nome na fonte do app. */
@Composable
private fun AppLines(style: IconStyle, color: Color, family: FontFamily, count: Int, iconSize: Dp) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SAMPLE_NAMES.take(count).forEachIndexed { i, name ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                SampleIcon(SAMPLE_GLYPHS[i], style, color, iconSize)
                Spacer(Modifier.width(6.dp))
                Text(name, color = color, fontSize = 10.sp, fontFamily = family, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** A barra de letras, em pontinhos. */
@Composable
private fun LetterDots(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(6.dp, 84.dp)) {
        val n = 12
        for (i in 0 until n) drawCircle(color.copy(alpha = .55f), size.width * .32f, androidx.compose.ui.geometry.Offset(size.width / 2, size.height * (i + .5f) / n))
    }
}
