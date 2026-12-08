package com.brendon978.menulauncher.ui

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Padrão visual do launcher: espaços, cantos, superfícies, texto e movimento.
 * Folha, busca, cartão e botão usam daqui, para tudo ficar alinhado e com a mesma cara.
 */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
}

object Radius {
    val s = 12.dp
    val m = 16.dp
    val l = 20.dp
    val xl = 28.dp
}

object Shapes {
    val s = RoundedCornerShape(Radius.s)
    val m = RoundedCornerShape(Radius.m)
    val l = RoundedCornerShape(Radius.l)
    val xl = RoundedCornerShape(Radius.xl)
    /** Folha de baixo: só os cantos de cima. */
    val sheet = RoundedCornerShape(topStart = Radius.xl, topEnd = Radius.xl)
}

object Surfaces {
    /** Fundo das telas cheias (busca, Ajustes). */
    val background = Color(0xFF0B0B0D)
    /** Cartão e folha. */
    val card = Color(0xFF151418)
    /** Cartão por cima de cartão (bloco de ícone, linha pressionada). */
    val raised = Color(0xFF1C1B20)
    val border = Color(0xFF26242B)
    /** Véu atrás da busca: a tela inicial aparece de leve. */
    val scrim = Color(0xF20B0B0D)
}

object Ink {
    val primary = Color(0xFFECE9E4)
    val secondary = Color(0xFF8D8992)
    /** Ícone e texto sobre bloco na cor do traço. */
    val onAccent = Color(0xFF0B0B0D)
}

/** Tipografia: a família vem do tema (fonte do app), aqui só tamanho, peso e espaço. */
object Type {
    val title = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = (-0.01).em, lineHeight = 26.sp)
    val body = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp)
    val caption = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, letterSpacing = 0.02.em)
    /** Rótulo de seção em caixa alta ("AÇÕES", "RESULTADOS"). */
    val overline = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.16.em)
}

/** Une a família do tema ao estilo do token (Text com style explícito não herda a família sozinho). */
@Composable
@ReadOnlyComposable
fun TextStyle.themed(): TextStyle = androidx.compose.material3.LocalTextStyle.current.merge(this)

/** Curvas padrão: mola macia (sem quicar) para o que se move, durações curtas para o que só aparece. */
object Motion {
    const val SHORT = 160
    const val MEDIUM = 240
    const val LONG = 360
    const val DAMPING = 0.82f
    const val STIFFNESS = Spring.StiffnessMediumLow

    fun <T> spring(): FiniteAnimationSpec<T> = spring(dampingRatio = DAMPING, stiffness = STIFFNESS)
    /** Deslocamentos (IntOffset) com a mesma mola. */
    val offset: FiniteAnimationSpec<IntOffset> = spring(dampingRatio = DAMPING, stiffness = STIFFNESS)
    fun <T> fade(duration: Int = MEDIUM): FiniteAnimationSpec<T> = tween(duration, easing = FastOutSlowInEasing)
}
