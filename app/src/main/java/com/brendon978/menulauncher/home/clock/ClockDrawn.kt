package com.brendon978.menulauncher.home.clock

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Motion
import kotlin.math.sin

/** Minuto do dia: a chave que dispara as animações (uma vez por minuto, nunca por quadro). */
private val ClockTime.minuteOfDay: Int get() = hour * 60 + minute

/**
 * Valor que anda até [target] quando o minuto muda; se voltar (virada do dia, da hora) pula direto,
 * para o ponteiro ou o arco não darem a volta ao contrário.
 */
@Composable
private fun rememberStep(target: Float, animate: Boolean): Float {
    val anim = remember { Animatable(target) }
    LaunchedEffect(target) {
        if (!animate || target < anim.value) anim.snapTo(target) else anim.animateTo(target, Motion.spring())
    }
    return anim.value
}

/**
 * Troca suave entre o texto anterior e o novo: devolve (anterior, atual, progresso 0..1).
 * Serve aos estilos desenhados, que acendem e apagam pontos/segmentos em vez de trocar o texto.
 */
@Composable
private fun rememberSwap(text: String, animate: Boolean): Triple<String, String, Float> {
    val shown = remember { arrayOf(text, text) }
    val t = remember { Animatable(1f) }
    LaunchedEffect(text) {
        if (shown[1] == text) return@LaunchedEffect
        shown[0] = shown[1]
        shown[1] = text
        if (!animate) { t.snapTo(1f); return@LaunchedEffect }
        t.snapTo(0f)
        t.animateTo(1f, tween(Motion.LONG))
    }
    return Triple(shown[0], shown[1], t.value)
}

/** O caractere na mesma posição contando da direita ("9:59" -> "10:00" alinha o minuto). */
private fun String.fromRight(i: Int, length: Int): Char? = getOrNull(this.length - length + i)

/** Separação RGB parada; um tremor curto na troca do minuto e um mais longo na hora cheia. */
@Composable
internal fun GlitchClock(time: ClockTime, color: Color, size: TextUnit, family: FontFamily, animate: Boolean) {
    val shake = remember { Animatable(0f) }
    val seen = remember { intArrayOf(time.minuteOfDay) }
    LaunchedEffect(time.minuteOfDay) {
        if (seen[0] == time.minuteOfDay || !animate) { seen[0] = time.minuteOfDay; return@LaunchedEffect }
        seen[0] = time.minuteOfDay
        shake.snapTo(1f)
        shake.animateTo(0f, tween(if (time.minute == 0) 900 else 320, easing = LinearEasing))
    }
    val style = TextStyle(fontSize = size, fontFamily = family, fontWeight = FontWeight.Medium, letterSpacing = (-0.01).em).withLayoutShadow()
    val base = with(LocalDensity.current) { 1.6.dp.toPx() }
    val far = with(LocalDensity.current) { 7.dp.toPx() }
    Box {
        Text(time.text, style = style.copy(color = Color(0xFF3BE8FF).copy(alpha = .6f), shadow = null), maxLines = 1, softWrap = false,
            modifier = Modifier.graphicsLayer {
                val p = shake.value
                translationX = -base - far * p * sin(p * 41f)
                translationY = far * .3f * p * sin(p * 23f)
            })
        Text(time.text, style = style.copy(color = Color(0xFFFF3B5C).copy(alpha = .6f), shadow = null), maxLines = 1, softWrap = false,
            modifier = Modifier.graphicsLayer {
                val p = shake.value
                translationX = base + far * p * sin(p * 37f + 1f)
            })
        Text(time.text, style = style.copy(color = color), maxLines = 1, softWrap = false,
            modifier = Modifier.graphicsLayer {
                val p = shake.value
                translationX = far * .4f * p * sin(p * 59f)
                alpha = 1f - .35f * p * (sin(p * 71f) * .5f + .5f)
            })
    }
}

/** Letreiro de neon: brilho em camadas na cor do traço; pisca uma vez quando o minuto muda. */
@Composable
internal fun NeonClock(time: ClockTime, color: Color, size: TextUnit, family: FontFamily, animate: Boolean) {
    val flicker = remember { Animatable(1f) }
    val seen = remember { intArrayOf(time.minuteOfDay) }
    LaunchedEffect(time.minuteOfDay) {
        if (seen[0] == time.minuteOfDay || !animate) { seen[0] = time.minuteOfDay; return@LaunchedEffect }
        seen[0] = time.minuteOfDay
        flicker.animateTo(1f, keyframes {
            durationMillis = 420
            .35f at 60
            1f at 120
            .6f at 200
            1f at 420
        })
    }
    val base = TextStyle(fontSize = size, fontFamily = family)
    val core = lerp(color, Color.White, .55f)
    Box(Modifier.graphicsLayer { alpha = flicker.value }) {
        Text(time.text, style = base.copy(color = color.copy(alpha = .5f), shadow = Shadow(color, blurRadius = 36f)), maxLines = 1, softWrap = false)
        Text(time.text, style = base.copy(color = color.copy(alpha = .8f), shadow = Shadow(color, blurRadius = 14f)), maxLines = 1, softWrap = false)
        Text(time.text, style = base.copy(color = core, shadow = Shadow(color.copy(alpha = .9f), blurRadius = 4f)), maxLines = 1, softWrap = false)
    }
}

/** Hora e, embaixo, uma barra fina com quanto do dia já passou. */
@Composable
internal fun ProgressClock(time: ClockTime, color: Color, size: TextUnit, family: FontFamily, animate: Boolean) {
    val frac = dayFraction(time.hour, time.minute)
    val shown by animateFloatAsState(frac, if (animate) Motion.spring() else tween(0), label = "dia")
    Column(Modifier.width(IntrinsicSize.Max)) {
        Digits(time.text, TextStyle(color = color, fontSize = size, fontFamily = family, fontWeight = FontWeight.Light, lineHeight = size, lineHeightStyle = TIGHT), animate)
        Spacer(Modifier.height(with(LocalDensity.current) { (size * .16f).toDp() }))
        Canvas(Modifier.fillMaxWidth().height(3.dp)) {
            val r = androidx.compose.ui.geometry.CornerRadius(this.size.height / 2)
            drawRoundRect(color.copy(alpha = .16f), cornerRadius = r)
            drawRoundRect(color, size = Size(this.size.width * shown, this.size.height), cornerRadius = r)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "${(frac * 100).toInt()}% do dia",
            style = TextStyle(color = color.copy(alpha = .55f), fontSize = size * .22f, fontFamily = family, letterSpacing = 0.06.em).withLayoutShadow(),
            maxLines = 1,
        )
    }
}

/** Dois arcos: o de fora enche com o minuto, o de dentro com a hora; hora pequena no centro. */
@Composable
internal fun RingsClock(time: ClockTime, color: Color, d: Dp, family: FontFamily, animate: Boolean) {
    val minute = rememberStep(time.minute / 60f, animate)
    val hour = rememberStep(((time.hour % 12) + time.minute / 60f) / 12f, animate)
    Box(Modifier.size(d), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(d)) {
            val w = size.minDimension
            val st = w * .06f
            ring(color.copy(alpha = .14f), color, minute, w / 2 - st / 2, st)
            ring(color.copy(alpha = .10f), color.copy(alpha = .6f), hour, w / 2 - st * 2.1f, st)
        }
        val fs = with(LocalDensity.current) { (d * .19f).toSp() }
        Text(time.text, style = TextStyle(color = Ink.primary, fontSize = fs, fontFamily = family, fontWeight = FontWeight.Normal).withLayoutShadow(), maxLines = 1)
    }
}

private fun DrawScope.ring(track: Color, fill: Color, frac: Float, radius: Float, stroke: Float) {
    val tl = Offset(center.x - radius, center.y - radius)
    val sz = Size(radius * 2, radius * 2)
    drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(stroke))
    if (frac > 0f) drawArc(fill, -90f, 360f * frac, false, tl, sz, style = Stroke(stroke, cap = StrokeCap.Round))
}

/** Analógico sem números: ponteiros finos, o dos minutos na cor do traço. */
@Composable
internal fun AnalogClock(time: ClockTime, color: Color, d: Dp, animate: Boolean) {
    // ângulo contínuo no dia: o ponteiro não volta para trás na virada da hora
    val minuteAngle = rememberStep(time.minuteOfDay * 6f, animate)
    val hourAngle = rememberStep(time.minuteOfDay * .5f, animate)
    Canvas(Modifier.size(d)) {
        val w = size.minDimension
        val r = w / 2
        drawCircle(Color.Black.copy(alpha = .18f), r)
        drawCircle(color.copy(alpha = .22f), r - w * .01f, style = Stroke(w * .014f))
        for (i in 0 until 12) {
            rotate(i * 30f) {
                val major = i % 3 == 0
                drawLine(
                    Ink.primary.copy(alpha = if (major) .7f else .25f),
                    Offset(center.x, center.y - r * .9f), Offset(center.x, center.y - r * (if (major) .78f else .84f)),
                    w * (if (major) .02f else .012f), StrokeCap.Round,
                )
            }
        }
        rotate(hourAngle) { drawLine(Ink.primary, center, Offset(center.x, center.y - r * .5f), w * .035f, StrokeCap.Round) }
        rotate(minuteAngle) { drawLine(color, Offset(center.x, center.y + r * .1f), Offset(center.x, center.y - r * .78f), w * .022f, StrokeCap.Round) }
        drawCircle(color, w * .035f)
        drawCircle(Color.Black.copy(alpha = .6f), w * .015f)
    }
}

/** Mostrador de 7 segmentos; os apagados ficam visíveis bem de leve. Segmento que muda acende/apaga com fade. */
@Composable
internal fun SegmentClock(time: ClockTime, color: Color, h: Dp, animate: Boolean) {
    val (old, now, t) = rememberSwap(time.text, animate)
    val text = now
    val cell = h * .52f
    val gap = h * .14f
    val colon = h * .2f
    val width = text.fold(0.dp) { acc, c -> acc + (if (c == ':') colon else cell) + gap } - gap
    Canvas(Modifier.size(width, h)) {
        val th = size.height * .1f
        var x = 0f
        text.forEachIndexed { i, c ->
            if (c == ':') {
                val cx = x + colon.toPx() / 2
                drawCircle(color, th * .55f, Offset(cx, size.height * .33f))
                drawCircle(color, th * .55f, Offset(cx, size.height * .67f))
                x += colon.toPx() + gap.toPx()
                return@forEachIndexed
            }
            val newMask = sevenSegments(c.digitToIntOrNull() ?: -1)
            val oldMask = old.fromRight(i, text.length)?.digitToIntOrNull()?.let { sevenSegments(it) } ?: newMask
            val w = cell.toPx()
            val l = x + th / 2
            val r = x + w - th / 2
            val top = th / 2
            val mid = size.height / 2
            val bot = size.height - th / 2
            val g = th * .7f
            val segs = listOf(
                Offset(l + g, top) to Offset(r - g, top),
                Offset(r, top + g) to Offset(r, mid - g),
                Offset(r, mid + g) to Offset(r, bot - g),
                Offset(l + g, bot) to Offset(r - g, bot),
                Offset(l, mid + g) to Offset(l, bot - g),
                Offset(l, top + g) to Offset(l, mid - g),
                Offset(l + g, mid) to Offset(r - g, mid),
            )
            segs.forEachIndexed { s, (a, b) ->
                val was = if (oldMask shr s and 1 == 1) 1f else 0f
                val isOn = if (newMask shr s and 1 == 1) 1f else 0f
                val on = was + (isOn - was) * t
                drawLine(color.copy(alpha = .08f + .92f * on), a, b, th, StrokeCap.Round)
            }
            x += w + gap.toPx()
        }
    }
}

/** Matriz de pontos de LED (5x7); os apagados ficam visíveis de leve. */
@Composable
internal fun DotsClock(time: ClockTime, color: Color, h: Dp, animate: Boolean) {
    val (old, text, t) = rememberSwap(time.text, animate)
    val pitch = h / 7
    val cols = text.sumOf { dotGlyph(it)[0].length } + (text.length - 1)
    Canvas(Modifier.size(pitch * cols, h)) {
        val p = pitch.toPx()
        val rad = p * .36f
        var col = 0
        text.forEachIndexed { i, c ->
            val now = dotGlyph(c)
            val before = old.fromRight(i, text.length)?.let { dotGlyph(it) }?.takeIf { it[0].length == now[0].length } ?: now
            for (row in 0 until 7) for (k in now[row].indices) {
                val was = if (before[row][k] == '1') 1f else 0f
                val isOn = if (now[row][k] == '1') 1f else 0f
                val on = was + (isOn - was) * t
                drawCircle(color.copy(alpha = .08f + .92f * on), rad, Offset((col + k) * p + p / 2, row * p + p / 2))
            }
            col += now[0].length + 1
        }
    }
}

/** Binário em colunas (HH MM): bolinha cheia = 1, só o contorno = 0. */
@Composable
internal fun BinaryClock(time: ClockTime, color: Color, h: Dp, animate: Boolean) {
    val (old, now, t) = rememberSwap("%02d%02d".format(time.hour, time.minute), animate)
    val cell = h / 4
    Row(verticalAlignment = Alignment.Bottom) {
        Canvas(Modifier.size(cell * 4 + cell * .8f, h)) {
            val p = cell.toPx()
            val rad = p * .34f
            fun cols(s: String) = binaryColumns(s.take(2).toInt(), s.drop(2).toInt())
            val a = cols(old)
            val b = cols(now)
            b.forEachIndexed { ci, bitsNow ->
                val x = ci * p + (if (ci >= 2) p * .8f else 0f) + p / 2
                bitsNow.forEachIndexed { bi, on ->
                    val row = 4 - bitsNow.size + bi
                    val was = if (a[ci][bi]) 1f else 0f
                    val v = was + ((if (on) 1f else 0f) - was) * t
                    val c = Offset(x, row * p + p / 2)
                    drawCircle(color.copy(alpha = .28f * (1f - v)), rad, c, style = Stroke(p * .07f))
                    if (v > 0f) drawCircle(color.copy(alpha = v), rad, c)
                }
            }
        }
    }
}
