package com.brendon978.menulauncher.pet

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

// ---- padrão visual dos menus e painéis do Glitch ----

/** Fundo da folha do menu. */
private val SHEET_BG = Color(0xFF151418)

/** Fundo dos cartões (menu e painéis de jogo). */
private val CARD_BG = Color(0xFF1C1B20)

private val CARD_SHAPE = RoundedCornerShape(20.dp)
private val PANEL_SHAPE = RoundedCornerShape(24.dp)

/** Números grandes dos placares: fonte do sistema, semibold, sempre a mesma largura por algarismo. */
private val BIG_NUMBER = FontFamily.Default

/** Entrada com mola dos painéis: cresce de 0,92 a 1 e aparece junto. */
@Composable
private fun Modifier.springIn(): Modifier {
    val k = remember { Animatable(0f) }
    LaunchedEffect(Unit) { k.animateTo(1f, spring(dampingRatio = .62f, stiffness = Spring.StiffnessMediumLow)) }
    return graphicsLayer {
        val v = k.value
        val s = .92f + .08f * v
        scaleX = s
        scaleY = s
        alpha = v.coerceIn(0f, 1f)
    }
}

/** Cartão flutuante dos jogos: cantos arredondados, sombra e entrada com mola. */
@Composable
fun GlitchPanel(color: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .springIn()
            .shadow(18.dp, PANEL_SHAPE, ambientColor = Color.Black, spotColor = Color.Black)
            .background(CARD_BG, PANEL_SHAPE)
            .border(1.dp, color.copy(alpha = .12f), PANEL_SHAPE)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Botão padrão dos painéis: pílula de 44 dp; o principal vem cheio na cor do traço. */
@Composable
fun PillButton(text: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .height(44.dp)
            .clip(shape)
            .background(if (primary) color else color.copy(alpha = .14f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (primary) SHEET_BG else color, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

/** Número grande de placar com o rótulo pequeno embaixo. */
@Composable
private fun ScoreNumber(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 34.sp, lineHeight = 36.sp, fontFamily = BIG_NUMBER, fontWeight = FontWeight.SemiBold)
        Text(label, color = color.copy(alpha = .6f), fontSize = 12.sp)
    }
}

// ---- balão de fala ----

/** Balão com o rabinho no meio de baixo, num contorno só (a borda e a sombra seguem o rabinho). */
private class BubbleShape(private val corner: Dp, private val tail: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { corner.toPx() }
        val th = with(density) { tail.toPx() }
        val body = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height - th, CornerRadius(r))) }
        val cx = size.width / 2
        val tip = Path().apply {
            moveTo(cx - th * 1.2f, size.height - th - 1f)
            lineTo(cx, size.height)
            lineTo(cx + th * 1.2f, size.height - th - 1f)
            close()
        }
        return Outline.Generic(Path.combine(PathOperation.Union, body, tip))
    }
}

private val BUBBLE_TAIL = 7.dp
private val BUBBLE_SHAPE = BubbleShape(16.dp, BUBBLE_TAIL)

/**
 * Balão de fala: entra com mola, sai com fade. [text] nulo esconde (o último texto fica até sumir).
 * [place] recebe largura e altura medidas e devolve onde pôr o balão; roda na fase de layout,
 * então pode ler a posição do Glitch a cada quadro sem recompor nada.
 */
@Composable
fun GlitchSpeech(text: String?, color: Color, place: Density.(width: Int, height: Int) -> IntOffset) {
    var last by remember { mutableStateOf(text.orEmpty()) }
    if (text != null) last = text
    AnimatedVisibility(
        visible = text != null,
        modifier = Modifier.layout { m, c ->
            val p = m.measure(c.copy(minWidth = 0, minHeight = 0))
            layout(p.width, p.height) { p.place(place(p.width, p.height)) }
        },
        enter = fadeIn(tween(120)) + scaleIn(spring(dampingRatio = .55f, stiffness = Spring.StiffnessMedium), initialScale = .7f, transformOrigin = TransformOrigin(.5f, 1f)),
        exit = fadeOut(tween(220)),
    ) {
        Text(
            last,
            color = color,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(bottom = 4.dp, start = 4.dp, end = 4.dp) // espaço para a sombra
                .widthIn(max = 240.dp)
                .shadow(6.dp, BUBBLE_SHAPE, ambientColor = Color.Black, spotColor = Color.Black)
                .background(Color(0xF2151418), BUBBLE_SHAPE)
                .border(1.dp, color.copy(alpha = .35f), BUBBLE_SHAPE)
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp + BUBBLE_TAIL),
        )
    }
}

// ---- menu (toque duplo no Glitch) ----

/**
 * Folha de baixo com tudo o que dá para fazer com ele, em seções ([playMenuSections]).
 * Escolher fecha a folha com a animação dela e só então roda a ação.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayMenu(
    color: Color,
    name: String,
    look: GlitchLook,
    bond: Float,
    doing: String?,
    talkTo: String?,
    canFocus: Boolean,
    onAction: (PlayAction) -> Unit,
    onClose: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun pick(a: PlayAction) {
        scope.launch { sheet.hide() }.invokeOnCompletion { onAction(a) }
    }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = sheet,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = SHEET_BG,
        contentColor = color,
        scrimColor = Color.Black.copy(alpha = .45f),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(36.dp, 4.dp).background(color.copy(alpha = .3f), RoundedCornerShape(2.dp)))
        },
    ) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            MenuHeader(color, bond, doing, name, look)
            playMenuSections(canTalk = talkTo != null, canFocus = canFocus).forEach { section ->
                Text(
                    section.title.uppercase(),
                    color = color.copy(alpha = .55f),
                    fontSize = 11.sp,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 10.dp, bottom = 8.dp, start = 2.dp),
                )
                section.actions.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { a ->
                            ActionCard(
                                action = a,
                                // nome curto da IA cabe no cartão (o balão do ícone já diz "falar"); longo, fica "Falar"
                                label = if (a == PlayAction.TALK && talkTo != null && talkTo.length <= 10) talkTo else a.label,
                                color = color,
                                onClick = { pick(a) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** Nome, o que ele está fazendo e o vínculo numa barra fina. */
@Composable
private fun MenuHeader(color: Color, bond: Float, doing: String?, name: String, look: GlitchLook) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).background(color.copy(alpha = .14f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(28.dp, 36.dp)) { drawRobot(color, RobotPose(), size.height, look) }
            }
            Column(Modifier.padding(start = 12.dp).weight(1f)) {
                Text(name, color = color, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!doing.isNullOrBlank()) Text(doing, color = color.copy(alpha = .6f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Vínculo", color = color.copy(alpha = .55f), fontSize = 11.sp, modifier = Modifier.width(56.dp))
            Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = .14f))) {
                Box(Modifier.fillMaxWidth(bondFraction(bond)).height(4.dp).background(color, RoundedCornerShape(2.dp)))
            }
        }
    }
}

@Composable
private fun ActionCard(action: PlayAction, label: String, color: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .height(88.dp)
            .clip(CARD_SHAPE)
            .background(CARD_BG, CARD_SHAPE)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(40.dp).background(color.copy(alpha = .14f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(22.dp)) { drawPlayIcon(action, color) }
        }
        Text(
            label,
            color = color.copy(alpha = .92f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** Ícones de contorno do menu, desenhados num quadrado de lado [DrawScope.size]. */
fun DrawScope.drawPlayIcon(action: PlayAction, color: Color) {
    val w = size.minDimension
    val u = w / 24f
    val st = Stroke(1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(x * u, y * u)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(color, p(x1, y1), p(x2, y2), st.width, StrokeCap.Round)
    fun circle(x: Float, y: Float, r: Float) = drawCircle(color, r * u, p(x, y), style = st)
    fun path(build: Path.() -> Unit) = drawPath(Path().apply(build), color, style = st)
    when (action) {
        PlayAction.BALL -> {
            circle(12f, 12f, 8.5f)
            path { moveTo(4.5f * u, 9f * u); quadraticTo(12f * u, 12f * u, 19.5f * u, 9f * u) }
            path { moveTo(12f * u, 3.5f * u); quadraticTo(8f * u, 12f * u, 12f * u, 20.5f * u) }
        }
        PlayAction.TICKLE -> {
            // pena
            path { moveTo(5f * u, 20f * u); quadraticTo(9f * u, 9f * u, 19f * u, 4f * u) }
            path { moveTo(19f * u, 4f * u); quadraticTo(19f * u, 13f * u, 9f * u, 15.5f * u) }
            line(10f, 12f, 13.5f, 12.5f)
            line(12.5f, 9f, 16f, 9.3f)
        }
        PlayAction.MEMORY -> {
            for ((x, y) in listOf(4f to 4f, 13f to 4f, 4f to 13f, 13f to 13f)) {
                drawRoundRect(color, p(x, y), Size(7f * u, 7f * u), CornerRadius(2f * u), style = st)
            }
            drawRoundRect(color.copy(alpha = color.alpha * .45f), p(13f, 13f), Size(7f * u, 7f * u), CornerRadius(2f * u))
        }
        PlayAction.FLY -> path {
            // aviãozinho de papel
            moveTo(3f * u, 11f * u); lineTo(21f * u, 4f * u); lineTo(15f * u, 20f * u); lineTo(11f * u, 13f * u); close()
            moveTo(11f * u, 13f * u); lineTo(21f * u, 4f * u)
        }
        PlayAction.DUEL -> path {
            moveTo(13.5f * u, 2.5f * u); lineTo(5.5f * u, 13.5f * u); lineTo(11.5f * u, 13.5f * u)
            lineTo(10.5f * u, 21.5f * u); lineTo(18.5f * u, 10.5f * u); lineTo(12.5f * u, 10.5f * u); close()
        }
        PlayAction.JOKENPO -> {
            // tesoura
            circle(6.5f, 17.5f, 3f)
            circle(17.5f, 17.5f, 3f)
            line(8.5f, 15.3f, 17f, 3.5f)
            line(15.5f, 15.3f, 7f, 3.5f)
        }
        PlayAction.HIDE -> {
            // olho espiando
            path { moveTo(2.5f * u, 12f * u); quadraticTo(12f * u, 3f * u, 21.5f * u, 12f * u); quadraticTo(12f * u, 21f * u, 2.5f * u, 12f * u); close() }
            circle(12f, 12f, 3.2f)
        }
        PlayAction.TAG -> {
            // alvo
            circle(12f, 12f, 8.5f)
            circle(12f, 12f, 4.5f)
            drawCircle(color, 1.4f * u, p(12f, 12f))
        }
        PlayAction.BUBBLES -> {
            circle(9f, 14f, 5.5f)
            circle(17.5f, 8f, 3.5f)
            circle(18f, 17.5f, 2f)
            path { moveTo(6f * u, 12f * u); quadraticTo(6.5f * u, 10f * u, 8.5f * u, 9.5f * u) }
        }
        PlayAction.BUGS -> {
            drawOval(color, p(8f, 7.5f), Size(8f * u, 12f * u), style = st)
            circle(12f, 5f, 2f)
            line(12f, 10f, 12f, 19f)
            for (y in listOf(10f, 13.5f, 17f)) { line(8f, y, 4f, y - 1.5f); line(16f, y, 20f, y - 1.5f) }
        }
        PlayAction.PHOTO -> {
            drawRoundRect(color, p(3f, 7f), Size(18f * u, 13f * u), CornerRadius(3f * u), style = st)
            path { moveTo(8f * u, 7f * u); lineTo(9.5f * u, 4.5f * u); lineTo(14.5f * u, 4.5f * u); lineTo(16f * u, 7f * u) }
            circle(12f, 13.5f, 3.6f)
        }
        PlayAction.FOCUS -> {
            // cronômetro
            circle(12f, 13.5f, 7.5f)
            line(12f, 13.5f, 12f, 9f)
            line(10f, 3f, 14f, 3f)
            line(12f, 3f, 12f, 6f)
        }
        PlayAction.TALK -> path {
            addRoundRect(RoundRect(3f * u, 4f * u, 21f * u, 16f * u, CornerRadius(4f * u)))
            moveTo(8f * u, 16f * u); lineTo(7f * u, 20.5f * u); lineTo(12f * u, 16f * u)
        }
        PlayAction.LOOK -> {
            // cabide: trocar de roupa
            circle(12f, 5f, 2f)
            path { moveTo(12f * u, 7f * u); lineTo(12f * u, 9f * u); lineTo(3f * u, 16f * u); lineTo(21f * u, 16f * u); lineTo(12f * u, 9f * u) }
            line(6f, 19.5f, 18f, 19.5f)
        }
    }
}

// ---- painéis dos jogos ----

/** Painel do jokenpô: escolher a mão, ou jogar de novo / parar. [outcome] é o seu resultado na rodada. */
@Composable
fun JokenpoPanel(color: Color, choosing: Boolean, outcome: Outcome?, onHand: (Hand) -> Unit, onAgain: () -> Unit, onStop: () -> Unit, modifier: Modifier = Modifier) {
    GlitchPanel(color, modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when {
                    choosing -> "Escolhe a mão"
                    outcome == Outcome.WIN -> "Você ganhou"
                    outcome == Outcome.LOSE -> "Ele ganhou"
                    outcome == Outcome.DRAW -> "Empate"
                    else -> "Jokenpô"
                },
                color = color,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (choosing) {
                    PillButton("Pedra", color, { onHand(Hand.ROCK) })
                    PillButton("Papel", color, { onHand(Hand.PAPER) })
                    PillButton("Tesoura", color, { onHand(Hand.SCISSORS) })
                } else {
                    PillButton("De novo", color, onAgain, primary = true)
                    PillButton("Chega", color, onStop)
                }
            }
        }
    }
}

/** Memória: os quatro blocos acendem em sequência e você repete. */
@Composable
fun MemoryPanel(color: Color, lit: Int?, enabled: Boolean, score: Int, best: Int, onPad: (Int) -> Unit, modifier: Modifier = Modifier) {
    GlitchPanel(color, modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (enabled) "Sua vez!" else "Olha bem...", color = color, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            for (row in 0..1) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (col in 0..1) {
                    val pad = row * 2 + col
                    val shape = RoundedCornerShape(20.dp)
                    Box(
                        Modifier
                            .size(78.dp)
                            .clip(shape)
                            .background(if (lit == pad) color else color.copy(alpha = .1f), shape)
                            .border(1.5.dp, color.copy(alpha = if (lit == pad) 1f else .45f), shape)
                            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = enabled) { onPad(pad) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                ScoreNumber("$score", "rodada", color)
                if (best > 0) ScoreNumber("$best", "recorde", color.copy(alpha = .75f))
            }
        }
    }
}

/** Duelo: o aviso grande no meio e o placar embaixo. */
@Composable
fun DuelPanel(color: Color, message: String, you: Int, him: Int, best: Long, modifier: Modifier = Modifier, name: String = GLITCH_DEFAULT_NAME) {
    GlitchPanel(color, modifier.widthIn(min = 240.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(message, color = color, fontSize = 40.sp, lineHeight = 44.sp, fontFamily = BIG_NUMBER, fontWeight = FontWeight.SemiBold)
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                ScoreNumber("$you", "você", color)
                Text("×", color = color.copy(alpha = .4f), fontSize = 22.sp)
                ScoreNumber("$him", name, color)
            }
            if (best > 0L) Text("recorde $best ms", color = color.copy(alpha = .6f), fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
        }
    }
}

/** Placar do voo, no alto da tela. */
@Composable
fun FlyHud(color: Color, score: Int, best: Int) {
    Box(Modifier.fillMaxSize().padding(top = 48.dp), contentAlignment = Alignment.TopCenter) {
        GlitchPanel(color) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                ScoreNumber("$score", "muros", color)
                if (best > 0) ScoreNumber("$best", "recorde", color.copy(alpha = .75f))
            }
        }
    }
}
