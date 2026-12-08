package com.brendon978.menulauncher.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.brendon978.menulauncher.music.MediaListener
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.brendon978.menulauncher.settings.IconStyle
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.LocalIconStyle
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import com.brendon978.menulauncher.pet.GlitchSignals
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.icons.IconRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Ícone de contorno desenhado fora da thread principal (a conversão do monocromático custa um pouco).
 * No estilo [IconStyle.TILE] ou [IconStyle.SOLID] o contorno vai dentro de um bloco ([iconBoxSize]).
 */
@Composable
fun AppIcon(
    entry: AppEntry,
    override: String?,
    color: Int,
    size: Dp,
    renderer: IconRenderer,
    tracksBadge: Boolean = false,
    style: IconStyle = LocalIconStyle.current,
) {
    val box = iconBoxSize(size, style)
    val glyph = iconGlyphSize(size, style)
    val px = with(LocalDensity.current) { glyph.roundToPx() }
    // bloco cheio: o desenho sai escuro por cima da cor do traço
    val ink = if (style == IconStyle.SOLID) Ink.onAccent.toArgb() else color
    val bmp by produceState<ImageBitmap?>(null, entry.key, override, ink, px) {
        value = withContext(Dispatchers.Default) { renderer.iconFor(entry, override, px, ink) }
    }
    val b = bmp
    // bolinha de notificação: só aparece se o app tem notificação "de verdade"
    val badges by MediaListener.badges.collectAsState()
    val pkg = entry.key.packageName
    val badged = pkg in badges && pkg !in GlitchSignals.eaten
    // só a lista da tela inicial marca onde a bolinha está: a busca abre por cima e tem outra posição
    val tracked = badged && tracksBadge
    if (tracked) DisposableEffect(pkg) { onDispose { GlitchSignals.badgeSpots.remove(pkg) } }
    Box(Modifier.size(box).then(if (tracked) Modifier.onGloballyPositioned { GlitchSignals.badgeSpots[pkg] = it.boundsInRoot() } else Modifier)) {
        IconFrame(Color(color), box, style) {
            if (b != null) Image(b, contentDescription = null, modifier = Modifier.size(glyph))
        }
        if (badged) {
            Canvas(Modifier.size(box)) {
                val r = this.size.minDimension * (if (style == IconStyle.OUTLINE) .17f else .13f)
                val c = Offset(this.size.width - r * .6f, r * .6f)
                drawCircle(Color(0xFF0C0C0E), r + 1.6f, c)
                drawCircle(if (style == IconStyle.SOLID) Ink.primary else Color(color), r, c)
            }
        }
    }
}

/** Tamanho que o ícone ocupa: o bloco é um pouco maior que o contorno sozinho. */
fun iconBoxSize(size: Dp, style: IconStyle): Dp = if (style == IconStyle.OUTLINE) size else size * 1.32f

/** Tamanho do desenho dentro do bloco (o bloco deixa respiro em volta). */
fun iconGlyphSize(size: Dp, style: IconStyle): Dp = if (style == IconStyle.OUTLINE) size else size * .8f

/**
 * Moldura do ícone no estilo escolhido: nada (contorno), bloco com a cor a ~14% e borda sutil,
 * ou bloco cheio na cor do traço. Cantos a ~30% do tamanho. Também serve de prévia nos Ajustes.
 */
@Composable
fun IconFrame(color: Color, box: Dp, style: IconStyle, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(box * .3f)
    val frame = when (style) {
        IconStyle.OUTLINE -> Modifier
        IconStyle.TILE -> Modifier.background(color.copy(alpha = .14f), shape).border(1.dp, color.copy(alpha = .22f), shape)
        IconStyle.SOLID -> Modifier.background(color, shape)
    }
    Box(Modifier.size(box).then(frame), contentAlignment = Alignment.Center) { content() }
}
