package com.brendon978.menulauncher.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import com.brendon978.menulauncher.ui.Motion
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.apps.LetterIndex
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Barra ★ A–Z # na borda direita, curva para dentro no meio (como no esboço).
 * Tocar ou arrastar seleciona; letra sem apps fica apagada e é pulada (vale a vizinha com app).
 * Arrastando, as letras perto do dedo crescem em onda (lupa) e um balão grande mostra a letra ao lado do dedo.
 * Com [autoHide], some depois de ~2 s sem toque e fica só uma alça fina; tocar na borda (24 dp) traz de volta.
 */
@Composable
fun AlphabetBar(
    selected: Char,
    available: Set<Char>,
    color: Color,
    onSelect: (Char) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    autoHide: Boolean = true,
) {
    val letters = LetterIndex.BAR
    val haptic = LocalHapticFeedback.current
    val currentSelected = rememberUpdatedState(selected)
    val currentOnSelect = rememberUpdatedState(onSelect)
    val currentAvailable = rememberUpdatedState(available)

    BoxWithConstraints(modifier) {
        val itemHeight = min(15.5.dp, maxHeight / letters.size)
        val barHeight = itemHeight * letters.size
        val density = LocalDensity.current
        val itemPx = with(density) { itemHeight.toPx() }
        // Altura de cada letra é fixa em dp: a fonte não pode crescer com a escala do sistema.
        val letterSize = with(density) { (itemHeight * 0.65f).toSp() }
        val slidePx = with(density) { 18.dp.toPx() }
        val bulgePx = with(density) { 16.dp.toPx() }

        var touching by remember { mutableStateOf(false) }
        // posição do dedo na barra (px a partir do topo); fica no último lugar ao soltar, para a onda baixar dali
        val finger = remember { mutableFloatStateOf(-1f) }
        var shown by remember { mutableStateOf(!autoHide) }
        var released by remember { mutableIntStateOf(0) }
        LaunchedEffect(autoHide) { if (!autoHide) shown = true }
        // some ~2 s depois do último toque (e nunca com o dedo em cima)
        LaunchedEffect(released, touching, autoHide) {
            if (autoHide && !touching) {
                delay(2_000)
                shown = false
            }
        }
        val reveal by animateFloatAsState(if (shown) 1f else 0f, Motion.spring(), label = "barra")
        val wave = animateFloatAsState(if (touching) 1f else 0f, Motion.spring(), label = "onda")

        fun touch(y: Float) {
            shown = true
            finger.floatValue = y
            val c = letterAt(y, itemPx, letters, currentAvailable.value)
            if (c != currentSelected.value) {
                // só vibra em letra com app (as vazias são puladas)
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currentOnSelect.value(c)
            }
        }
        // um só gesto para tocar e arrastar: a barra e a faixa da borda usam o mesmo
        val gestures = Modifier.pointerInput(itemPx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                touching = true
                touch(down.position.y)
                down.consume()
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                    if (!change.pressed) break
                    touch(change.position.y)
                    change.consume()
                }
                touching = false
                released++
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .height(barHeight)
                .graphicsLayer {
                    alpha = reveal
                    translationX = (1f - reveal) * slidePx
                }
                // sempre pega o toque, mesmo escondida: o dedo na área das letras não pode cair no fundo
                // (lá o toque longo abre os Ajustes)
                .then(gestures),
        ) {
            letters.forEachIndexed { i, letter ->
                val curve = curveOf(i, letters.size)
                val isSel = letter == selected
                val enabled = letter == LetterIndex.STAR || letter in available
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(itemHeight)
                        .padding(end = curve)
                        .graphicsLayer {
                            val f = finger.floatValue
                            val s = if (f < 0f) 1f else 1f + (waveScale(f / itemPx - (i + .5f)) - 1f) * wave.value
                            scaleX = s
                            scaleY = s
                            // a onda empurra as letras para dentro da tela, longe do polegar
                            translationX = -(s - 1f) * bulgePx
                            transformOrigin = TransformOrigin(1f, .5f)
                        }
                        .background(if (isSel) color else Color.Transparent, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp),
                ) {
                    Text(
                        letter.toString(),
                        fontSize = letterSize,
                        lineHeight = letterSize,
                        color = when {
                            isSel -> if (color.luminance() > 0.5f) Color.Black else Color.White
                            enabled -> color.copy(alpha = 0.85f)
                            else -> color.copy(alpha = 0.22f)
                        },
                    )
                }
            }
        }

        // faixa invisível na borda: com a barra escondida é ela que pega o toque; a alça fina mostra onde fica
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(width = 24.dp, height = barHeight)
                .then(gestures),
        ) {
            Canvas(Modifier.matchParentSize()) {
                val a = (1f - reveal) * .5f
                if (a <= 0.01f) return@Canvas
                val h = 44.dp.toPx()
                val x = size.width - 4.dp.toPx()
                drawLine(color.copy(alpha = a), Offset(x, size.height / 2 - h / 2), Offset(x, size.height / 2 + h / 2), 3.dp.toPx(), StrokeCap.Round)
            }
        }

        // Lupa na "barriga" da curva: o vão entre as letras do meio e a borda.
        SearchGlyph(
            color = color,
            onClick = onSearch,
            enabled = shown,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(y = -(itemHeight * (letters.size / 2f)) + 20.dp)
                .graphicsLayer { alpha = reveal; translationX = (1f - reveal) * slidePx },
        )

        LetterBubble(
            letter = selected,
            visible = touching,
            fingerY = finger.floatValue,
            barHeight = barHeight,
            curve = curveOf(letters.indexOf(selected).coerceAtLeast(0), letters.size),
            color = color,
            modifier = Modifier.align(Alignment.BottomEnd),
        )
    }
}

private fun curveOf(i: Int, count: Int) = (sin(i / (count - 1).toFloat() * PI) * 22).roundToInt().dp

/** Alvo de toque estreito (cabe no vão da curva) e alto, para o polegar acertar sem pegar as letras. */
@Composable
private fun SearchGlyph(color: Color, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val currentOnClick = rememberUpdatedState(onClick)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = 24.dp, height = 40.dp)
            // escondida não pode ser alvo de toque: um clickable desligado por cima da faixa da borda
            // recebia o toque sem consumir, e o toque longo chegava ao fundo (abria os Ajustes)
            .then(
                if (enabled) Modifier
                    // o toque (curto ou longo) é consumido aqui: nunca vira o toque longo do fundo
                    .pointerInput(Unit) { detectTapGestures(onTap = { currentOnClick.value() }) }
                    .semantics { onClick(label = "Buscar app") { currentOnClick.value(); true } }
                else Modifier,
            ),
    ) {
        Canvas(Modifier.size(16.dp)) {
            val w = size.width
            val stroke = w * 0.12f
            drawCircle(color, radius = w * 0.32f, center = Offset(w * 0.42f, w * 0.42f), style = Stroke(stroke))
            drawLine(color, Offset(w * 0.66f, w * 0.66f), Offset(w * 0.92f, w * 0.92f), stroke, StrokeCap.Round)
        }
    }
}

/** Balão grande ao lado do dedo, com a letra escolhida; cresce com mola ao encostar e some ao soltar. */
@Composable
private fun LetterBubble(
    letter: Char,
    visible: Boolean,
    fingerY: Float,
    barHeight: Dp,
    curve: Dp,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val size = 64.dp
    val scale by animateFloatAsState(if (visible) 1f else 0f, Motion.spring(), label = "bubble-scale")
    if (scale < 0.01f || fingerY < 0f) return
    val density = LocalDensity.current
    // centro do balão na altura do dedo (a barra está ancorada embaixo)
    val y = with(density) { fingerY.toDp() } - barHeight + size / 2
    // longe o bastante para o polegar e a onda não cobrirem
    val x = -(curve + 64.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .offset(x = x, y = y.coerceAtMost(0.dp))
            .requiredSize(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = scale.coerceIn(0f, 1f)
                transformOrigin = TransformOrigin(1f, 0.5f)
            }
            .background(color, CircleShape),
    ) {
        Text(
            letter.toString(),
            color = if (color.luminance() > 0.5f) Color.Black else Color.White,
            fontSize = with(density) { 30.dp.toSp() },
        )
    }
}
