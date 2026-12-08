package com.brendon978.menulauncher.home.clock

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.settings.ClockStyle
import com.brendon978.menulauncher.settings.LauncherFont
import com.brendon978.menulauncher.ui.LocalClockFont
import com.brendon978.menulauncher.ui.Motion
import com.brendon978.menulauncher.ui.family
import kotlin.math.roundToInt

/**
 * O relógio num dos estilos. [size] é o tamanho de referência do texto (52 sp na tela inicial,
 * ~20 sp na prévia dos Ajustes); os estilos desenhados derivam a altura dele.
 * [centered] alinha ao centro (Minimal); [stacked] põe o minuto embaixo da hora (Painel).
 * Nada fica rodando por quadro: só se mexe quando [time] muda.
 */
@Composable
fun ClockFace(
    time: ClockTime,
    style: ClockStyle,
    color: Color,
    size: TextUnit,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    stacked: Boolean = false,
    animate: Boolean = true,
    font: LauncherFont? = LocalClockFont.current,
    /** Alinhamento do texto que quebra linha (por extenso); null segue [centered]. */
    textAlign: TextAlign? = null,
) {
    val family = font?.family
    val px = with(LocalDensity.current) { size.toDp() }
    when (style) {
        ClockStyle.WORDS -> WordsClock(time, color, size, family, textAlign ?: if (centered) TextAlign.Center else TextAlign.Start, animate, modifier)
        else -> FitWidth(modifier) {
            when (style) {
                ClockStyle.CLASSIC -> Digits(time.text, TextStyle(color = color, fontSize = size, fontWeight = FontWeight.ExtraLight, fontFamily = family), animate)
                ClockStyle.THIN -> Digits(
                    time.text,
                    TextStyle(color = color, fontSize = size * 1.15f, fontWeight = FontWeight.Thin, letterSpacing = (-0.02).em, fontFamily = family),
                    animate,
                )
                ClockStyle.MONO -> Digits(
                    time.text,
                    TextStyle(color = color, fontSize = size * .85f, fontWeight = FontWeight.Medium, fontFamily = family ?: FontFamily.Monospace),
                    animate,
                )
                ClockStyle.DISPLAY -> DisplayClock(time, color, if (stacked) size * 1.23f else size, family, stacked, animate)
                ClockStyle.SERIF -> SerifClock(time, color, size, family ?: LauncherFont.PLAYFAIR.family, stacked, animate)
                ClockStyle.FLIP -> FlipClock(time, color, size, family ?: LauncherFont.BEBAS_NEUE.family, animate)
                ClockStyle.GLITCH -> GlitchClock(time, color, size, family ?: LauncherFont.SPACE_GROTESK.family, animate)
                ClockStyle.NEON -> NeonClock(time, color, size, family ?: LauncherFont.MONOTON.family, animate)
                ClockStyle.PROGRESS -> ProgressClock(time, color, size, family ?: LauncherFont.INTER.family, animate)
                ClockStyle.RINGS -> RingsClock(time, color, px * 1.9f, family ?: LauncherFont.INTER.family, animate)
                ClockStyle.ANALOG -> AnalogClock(time, color, px * 1.9f, animate)
                ClockStyle.SEGMENT -> SegmentClock(time, color, px * .95f, animate)
                ClockStyle.DOTS -> DotsClock(time, color, px * .95f, animate)
                ClockStyle.BINARY -> BinaryClock(time, color, px * 1.25f, animate)
                ClockStyle.WORDS -> Unit
            }
        }
    }
}

/** Tamanho de referência para cada lugar onde o relógio aparece. */
object ClockSize {
    val home = 52.sp
    val big = 76.sp
    val panel = 52.sp
}

/** Encolhe o conteúdo (sem quebrar linha) quando ele não cabe na largura: fonte larga na faixa estreita do Painel. */
@Composable
internal fun FitWidth(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val p = measurables.first().measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
        val scale = if (constraints.hasBoundedWidth && p.width > constraints.maxWidth) constraints.maxWidth / p.width.toFloat() else 1f
        layout((p.width * scale).roundToInt(), (p.height * scale).roundToInt()) {
            p.placeWithLayer(0, 0) {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

internal val TIGHT = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)

/** A sombra vem do layout (Minimal e Console põem uma suave para ler em papel de parede claro). */
@Composable
internal fun TextStyle.withLayoutShadow(): TextStyle = copy(shadow = shadow ?: LocalTextStyle.current.shadow)

/** Cada dígito troca com um deslize vertical quando muda (só o que mudou se mexe). */
@Composable
internal fun Digits(text: String, textStyle: TextStyle, animate: Boolean, modifier: Modifier = Modifier) {
    val style = textStyle.withLayoutShadow()
    if (!animate) {
        Text(text, style = style, maxLines = 1, softWrap = false, modifier = modifier)
        return
    }
    Row(modifier) {
        // da direita para a esquerda: "9:59" -> "10:00" mantém o minuto no mesmo lugar
        text.indices.forEach { i ->
            key(text.length - i) {
                AnimatedContent(
                    targetState = text[i],
                    transitionSpec = {
                        (slideInVertically(Motion.offset) { -it } + fadeIn(Motion.fade())) togetherWith
                            (slideOutVertically(Motion.offset) { it } + fadeOut(Motion.fade(Motion.SHORT))) using SizeTransform(clip = true)
                    },
                    contentAlignment = Alignment.Center,
                    label = "digito",
                ) { c -> Text(c.toString(), style = style, maxLines = 1, softWrap = false) }
            }
        }
    }
}

/** Hora na cor do traço, minuto claro, pesado. */
@Composable
private fun DisplayClock(time: ClockTime, color: Color, fs: TextUnit, family: FontFamily?, stacked: Boolean, animate: Boolean) {
    val heavy = TextStyle(fontSize = fs, fontWeight = FontWeight.Black, letterSpacing = (-0.03).em, lineHeight = fs * 0.92f, lineHeightStyle = TIGHT, fontFamily = family)
    val hour = time.text.substringBefore(':')
    val minute = time.text.substringAfter(':')
    if (stacked) Column {
        Digits(hour.padStart(2, '0'), heavy.copy(color = color), animate)
        Digits(minute, heavy.copy(color = Color.White), animate)
    } else Row {
        Digits(hour, heavy.copy(color = color), animate)
        Digits(":", heavy.copy(color = color.copy(alpha = .55f)), animate = false)
        Digits(minute, heavy.copy(color = Color.White), animate)
    }
}

/** Serifado: números elegantes, dois-pontos apagado; no Painel, hora e minuto empilhados. */
@Composable
private fun SerifClock(time: ClockTime, color: Color, fs: TextUnit, family: FontFamily, stacked: Boolean, animate: Boolean) {
    val base = TextStyle(color = color, fontSize = fs * 1.08f, fontFamily = family, fontWeight = FontWeight.Normal, lineHeight = fs, lineHeightStyle = TIGHT)
    val hour = time.text.substringBefore(':')
    val minute = time.text.substringAfter(':')
    if (stacked) Column {
        Digits(hour, base, animate)
        Digits(minute, base.copy(color = color.copy(alpha = .7f)), animate)
    } else Row(verticalAlignment = Alignment.CenterVertically) {
        Digits(hour, base, animate)
        Digits(":", base.copy(color = color.copy(alpha = .4f)), animate = false)
        Digits(minute, base, animate)
    }
}

/** Por extenso, em minúsculas; troca com um esmaecer suave. Quebra linha em vez de encolher. */
@Composable
private fun WordsClock(time: ClockTime, color: Color, size: TextUnit, family: FontFamily?, align: TextAlign, animate: Boolean, modifier: Modifier) {
    val words = remember(time.hour, time.minute) { timeInWords(time.hour, time.minute) }
    val style = TextStyle(
        color = color,
        fontSize = size * .56f,
        lineHeight = size * .64f,
        fontFamily = family ?: LauncherFont.MANROPE.family,
        fontWeight = FontWeight.Light,
        letterSpacing = (-0.01).em,
        textAlign = align,
    ).withLayoutShadow()
    if (!animate) {
        Text(words, style = style, modifier = modifier)
        return
    }
    Crossfade(words, animationSpec = Motion.fade(Motion.LONG), modifier = modifier, label = "extenso") { w ->
        Text(w, style = style)
    }
}

/** Dígito em cartão que vira de cima para baixo quando muda. */
@Composable
private fun FlipClock(time: ClockTime, color: Color, size: TextUnit, family: FontFamily, animate: Boolean) {
    val h = with(LocalDensity.current) { (size * 1.3f).toDp() }
    val text = time.text
    Row(verticalAlignment = Alignment.CenterVertically) {
        text.indices.forEach { i ->
            key(text.length - i) {
                val c = text[i]
                if (c == ':') {
                    Text(":", style = TextStyle(color = color.copy(alpha = .5f), fontSize = size, fontFamily = family), modifier = Modifier.padding(horizontal = h * .06f))
                } else {
                    FlipCard(c, color, size, family, h, animate)
                }
            }
        }
    }
}

@Composable
private fun FlipCard(c: Char, color: Color, size: TextUnit, family: FontFamily, h: Dp, animate: Boolean) {
    val shown = remember { arrayOf(c, c) } // [anterior, atual]
    val turn = remember { Animatable(1f) }
    LaunchedEffect(c) {
        if (shown[1] == c) return@LaunchedEffect
        shown[0] = shown[1]
        shown[1] = c
        if (!animate) { turn.snapTo(1f); return@LaunchedEffect }
        turn.snapTo(0f)
        turn.animateTo(1f, tween(Motion.LONG + 120))
    }
    val p = turn.value
    // primeira metade: o cartão velho dobra para trás; segunda: o novo desce até ficar de frente
    val face = if (p < .5f) shown[0] else shown[1]
    val angle = if (p < .5f) -180f * p else 90f - 180f * (p - .5f)
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(h * .14f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .padding(horizontal = h * .03f)
            .size(h * .72f, h)
            .graphicsLayer {
                rotationX = angle
                cameraDistance = 12f * density
            }
            .background(com.brendon978.menulauncher.ui.Surfaces.raised, shape)
            .border(1.dp, com.brendon978.menulauncher.ui.Surfaces.border, shape),
    ) {
        Text(face.toString(), style = TextStyle(color = color, fontSize = size * 1.02f, fontFamily = family, lineHeight = size, lineHeightStyle = TIGHT), maxLines = 1)
        // a dobra do meio do cartão
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            drawLine(Color.Black.copy(alpha = .55f), androidx.compose.ui.geometry.Offset(0f, this.size.height / 2), androidx.compose.ui.geometry.Offset(this.size.width, this.size.height / 2), 1.5.dp.toPx())
        }
    }
}
