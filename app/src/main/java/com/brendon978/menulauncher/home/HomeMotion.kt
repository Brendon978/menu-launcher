package com.brendon978.menulauncher.home

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Animações do sistema desligadas (Opções do desenvolvedor ou acessibilidade): nada se mexe. */
fun animationsOn(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

/** Lido de novo a cada volta à tela inicial (o [key] muda): trocar no sistema vale sem reabrir o launcher. */
@Composable
fun rememberAnimationsOn(key: Any? = Unit): Boolean {
    val context = LocalContext.current
    return remember(key) { animationsOn(context) }
}

/** Toque leve ao tocar num app. */
@Composable
fun rememberLightTap(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return remember(haptic) { { haptic.performHapticFeedback(HapticFeedbackType.VirtualKey) } }
}

/**
 * Entrada em cascata ao voltar para a tela inicial: cada item aparece [index] x 30 ms depois do anterior,
 * subindo 16 dp com a mola padrão (ui/Tokens.kt). Na primeira vez que o item aparece ele já está no lugar.
 */
fun Modifier.cascadeIn(index: Int, signal: Int): Modifier = composed {
    val on = rememberAnimationsOn(signal)
    val seen = remember { mutableIntStateOf(signal) }
    val anim = remember { Animatable(1f) }
    // entre a troca do sinal e o efeito rodar há um quadro: o item já fica escondido nele
    val pending = on && signal != seen.intValue
    LaunchedEffect(signal) {
        if (signal == seen.intValue) return@LaunchedEffect
        seen.intValue = signal
        if (!on) { anim.snapTo(1f); return@LaunchedEffect }
        anim.snapTo(0f)
        delay(index.coerceAtMost(14) * 30L)
        anim.animateTo(1f, com.brendon978.menulauncher.ui.Motion.spring())
    }
    val shift = with(LocalDensity.current) { 16.dp.toPx() }
    graphicsLayer {
        val v = if (pending) 0f else anim.value
        alpha = v.coerceIn(0f, 1f)
        translationY = (1f - v) * shift
    }
}

/**
 * De onde o app foi aberto (posição na janela), para a animação crescer a partir dele.
 * Quem abre um app pega o ponto com [take]; toque antigo não vale (um gesto que abre app não usa o último ícone).
 */
object LaunchOrigin {
    private var rect: android.graphics.Rect? = null
    private var at = 0L

    fun mark(r: Rect) {
        rect = android.graphics.Rect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt())
        at = System.currentTimeMillis()
    }

    fun take(now: Long = System.currentTimeMillis()): android.graphics.Rect? =
        rect.takeIf { now - at < 1_500 }.also { rect = null }
}

/** Marca este item como origem da animação ao ser tocado (só observa o dedo, não consome o toque). */
fun Modifier.launchOrigin(): Modifier = composed {
    val bounds = remember { arrayOf(Rect.Zero) }
    this
        .onGloballyPositioned { bounds[0] = it.boundsInWindow() }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                LaunchOrigin.mark(bounds[0])
            }
        }
}
