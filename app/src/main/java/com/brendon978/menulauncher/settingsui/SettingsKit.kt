package com.brendon978.menulauncher.settingsui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.brendon978.menulauncher.ui.Glyph
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.Type
import com.brendon978.menulauncher.ui.themed

/** Cor de cada tela dos Ajustes: o bloco do ícone usa ela a ~14%. */
val SettingsPage.tint: Color
    get() = when (this) {
        SettingsPage.MAIN -> Ink.primary
        SettingsPage.STYLE -> Color(0xFFFF7A1A)
        SettingsPage.HOME -> Color(0xFFA0C4FF)
        SettingsPage.GLITCH, SettingsPage.STUDIO -> Color(0xFF8FD3B6)
        SettingsPage.WALLPAPER -> Color(0xFFC8A2FF)
        SettingsPage.GESTURES -> Color(0xFFFFD166)
        SettingsPage.SYSTEM -> Ink.primary
    }

val SettingsPage.pic: Pic
    get() = when (this) {
        SettingsPage.MAIN -> Pic.GEAR
        SettingsPage.STYLE -> Pic.PALETTE
        SettingsPage.HOME -> Pic.HOME
        SettingsPage.GLITCH, SettingsPage.STUDIO -> Pic.ROBOT
        SettingsPage.WALLPAPER -> Pic.IMAGE
        SettingsPage.GESTURES -> Pic.HAND
        SettingsPage.SYSTEM -> Pic.GEAR
    }

/** Ícones de contorno dos Ajustes, com o mesmo traço dos menus ([Glyph]). */
enum class Pic {
    PALETTE, HOME, ROBOT, IMAGE, HAND, GEAR, STAR, BOLT, CALENDAR, CLOCK, NOTE, MUSIC, PERSON, SEARCH, EYE_OFF,
    SWIPE_SIDE, ARROW_DOWN, ARROW_UP, DOUBLE_TAP, SPARK, FOLDER, REFRESH, DOWNLOAD, UPLOAD, CHECK, CHAT, SMILE,
    CAKE, CLOUD, PEOPLE, TARGET, TRASH, PULSE, LETTERS, LOCK, TIMER, HAT, PAW, LIST;

    fun draw(scope: DrawScope, c: Color) = with(scope) {
        val w = size.width
        val st = Stroke(w * .1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(c, Offset(w * x1, w * y1), Offset(w * x2, w * y2), w * .1f, StrokeCap.Round)
        fun path(vararg pts: Float, close: Boolean = false) = drawPath(
            Path().apply {
                moveTo(w * pts[0], w * pts[1])
                for (i in 2 until pts.size step 2) lineTo(w * pts[i], w * pts[i + 1])
                if (close) close()
            },
            c, style = st,
        )
        fun ring(x: Float, y: Float, r: Float) = drawCircle(c, w * r, Offset(w * x, w * y), style = st)
        fun dot(x: Float, y: Float, r: Float = .06f) = drawCircle(c, w * r, Offset(w * x, w * y))
        fun arrowHead(x: Float, y: Float, dx: Float, dy: Float) {
            // ponta de seta apontando para (dx, dy)
            val px = -dy
            val py = dx
            line(x, y, x - dx * .18f + px * .14f, y - dy * .18f + py * .14f)
            line(x, y, x - dx * .18f - px * .14f, y - dy * .18f - py * .14f)
        }
        when (this@Pic) {
            PALETTE -> {
                drawPath(Path().apply {
                    moveTo(w * .5f, w * .06f)
                    cubicTo(w * .1f, w * .06f, w * .02f, w * .5f, w * .2f, w * .76f)
                    cubicTo(w * .34f, w * .96f, w * .52f, w * .9f, w * .5f, w * .76f)
                    cubicTo(w * .48f, w * .62f, w * .62f, w * .6f, w * .76f, w * .64f)
                    cubicTo(w * .96f, w * .68f, w * .98f, w * .4f, w * .86f, w * .26f)
                    cubicTo(w * .76f, w * .12f, w * .64f, w * .06f, w * .5f, w * .06f)
                }, c, style = st)
                dot(.3f, .4f); dot(.48f, .26f); dot(.68f, .34f)
            }
            HOME -> {
                path(.08f, .48f, .5f, .1f, .92f, .48f)
                path(.2f, .38f, .2f, .9f, .8f, .9f, .8f, .38f)
                path(.42f, .9f, .42f, .64f, .58f, .64f, .58f, .9f)
            }
            ROBOT -> {
                drawRoundRect(c, Offset(w * .14f, w * .3f), Size(w * .72f, w * .56f), CornerRadius(w * .16f), style = st)
                line(.5f, .3f, .5f, .14f); dot(.5f, .1f, .07f)
                dot(.36f, .56f, .07f); dot(.64f, .56f, .07f)
                line(.4f, .72f, .6f, .72f)
            }
            IMAGE -> Glyph.IMAGE.draw(this, c)
            HAND -> {
                // dedo apontando, com o rastro do toque
                path(.42f, .92f, .3f, .66f, .3f, .5f, .38f, .48f, .44f, .58f, .44f, .2f, .5f, .14f, .56f, .2f, .56f, .48f, .72f, .5f, .8f, .58f, .78f, .92f)
                drawArc(c, 200f, 140f, false, Offset(w * .3f, w * .02f), Size(w * .4f, w * .3f), style = st)
            }
            GEAR -> Glyph.GEAR.draw(this, c)
            STAR -> Glyph.STAR.draw(this, c)
            BOLT -> path(.56f, .06f, .2f, .56f, .48f, .56f, .42f, .94f, .8f, .42f, .52f, .42f, close = true)
            CALENDAR -> {
                drawRoundRect(c, Offset(w * .1f, w * .18f), Size(w * .8f, w * .72f), CornerRadius(w * .12f), style = st)
                line(.1f, .4f, .9f, .4f); line(.32f, .08f, .32f, .26f); line(.68f, .08f, .68f, .26f)
                dot(.34f, .62f); dot(.5f, .62f); dot(.66f, .62f)
            }
            CLOCK -> { ring(.5f, .5f, .42f); path(.5f, .26f, .5f, .5f, .68f, .6f) }
            NOTE -> Glyph.PENCIL.draw(this, c)
            MUSIC -> {
                path(.36f, .76f, .36f, .16f, .86f, .08f, .86f, .66f)
                ring(.26f, .78f, .12f); ring(.76f, .68f, .12f)
            }
            PERSON -> Glyph.PERSON.draw(this, c)
            SEARCH -> Glyph.SEARCH.draw(this, c)
            EYE_OFF -> Glyph.EYE_OFF.draw(this, c)
            SWIPE_SIDE -> {
                drawRoundRect(c, Offset(w * .08f, w * .3f), Size(w * .56f, w * .4f), CornerRadius(w * .1f), style = st)
                line(.74f, .5f, .94f, .5f); arrowHead(.94f, .5f, 1f, 0f)
            }
            ARROW_DOWN -> { line(.5f, .1f, .5f, .86f); arrowHead(.5f, .88f, 0f, 1f); line(.14f, .1f, .86f, .1f) }
            ARROW_UP -> { line(.5f, .9f, .5f, .14f); arrowHead(.5f, .12f, 0f, -1f); line(.14f, .9f, .86f, .9f) }
            DOUBLE_TAP -> { dot(.5f, .5f, .1f); ring(.5f, .5f, .24f); ring(.5f, .5f, .42f) }
            SPARK -> {
                path(.5f, .06f, .6f, .4f, .94f, .5f, .6f, .6f, .5f, .94f, .4f, .6f, .06f, .5f, .4f, .4f, close = true)
            }
            FOLDER -> Glyph.FOLDER.draw(this, c)
            REFRESH -> {
                drawArc(c, -60f, 290f, false, Offset(w * .12f, w * .12f), Size(w * .76f, w * .76f), style = st)
                arrowHead(.69f, .17f, .5f, -.3f)
            }
            DOWNLOAD -> { line(.5f, .08f, .5f, .62f); arrowHead(.5f, .64f, 0f, 1f); path(.12f, .66f, .12f, .9f, .88f, .9f, .88f, .66f) }
            UPLOAD -> { line(.5f, .64f, .5f, .1f); arrowHead(.5f, .08f, 0f, -1f); path(.12f, .66f, .12f, .9f, .88f, .9f, .88f, .66f) }
            CHECK -> { ring(.5f, .5f, .42f); path(.3f, .52f, .44f, .66f, .72f, .36f) }
            CHAT -> path(.1f, .2f, .9f, .2f, .9f, .7f, .44f, .7f, .24f, .88f, .24f, .7f, .1f, .7f, close = true)
            SMILE -> {
                ring(.5f, .5f, .42f); dot(.36f, .4f); dot(.64f, .4f)
                drawArc(c, 20f, 140f, false, Offset(w * .3f, w * .36f), Size(w * .4f, w * .34f), style = st)
            }
            CAKE -> {
                drawRoundRect(c, Offset(w * .12f, w * .46f), Size(w * .76f, w * .44f), CornerRadius(w * .08f), style = st)
                path(.12f, .64f, .31f, .56f, .5f, .64f, .69f, .56f, .88f, .64f)
                line(.5f, .46f, .5f, .26f); dot(.5f, .14f, .07f)
            }
            CLOUD -> drawPath(Path().apply {
                moveTo(w * .24f, w * .78f)
                cubicTo(w * .04f, w * .78f, w * .04f, w * .5f, w * .24f, w * .5f)
                cubicTo(w * .26f, w * .24f, w * .62f, w * .2f, w * .68f, w * .44f)
                cubicTo(w * .96f, w * .4f, w * .98f, w * .78f, w * .76f, w * .78f)
                close()
            }, c, style = st)
            PEOPLE -> {
                ring(.34f, .32f, .14f)
                drawArc(c, 180f, 180f, false, Offset(w * .06f, w * .56f), Size(w * .56f, w * .5f), style = st)
                ring(.7f, .36f, .11f)
                drawArc(c, 200f, 140f, false, Offset(w * .5f, w * .6f), Size(w * .44f, w * .4f), style = st)
            }
            TARGET -> { ring(.5f, .5f, .42f); ring(.5f, .5f, .24f); dot(.5f, .5f, .07f) }
            TRASH -> Glyph.TRASH.draw(this, c)
            PULSE -> path(.06f, .54f, .3f, .54f, .4f, .26f, .56f, .8f, .66f, .46f, .94f, .46f)
            LETTERS -> {
                path(.08f, .86f, .26f, .2f, .44f, .86f); line(.15f, .62f, .37f, .62f)
                line(.62f, .2f, .92f, .2f); line(.62f, .5f, .86f, .5f); line(.62f, .8f, .92f, .8f)
            }
            LOCK -> {
                drawRoundRect(c, Offset(w * .16f, w * .44f), Size(w * .68f, w * .48f), CornerRadius(w * .1f), style = st)
                drawArc(c, 180f, 180f, false, Offset(w * .3f, w * .1f), Size(w * .4f, w * .62f), style = st)
                dot(.5f, .66f, .07f)
            }
            TIMER -> { ring(.5f, .56f, .36f); line(.5f, .56f, .5f, .38f); line(.4f, .08f, .6f, .08f); line(.5f, .08f, .5f, .2f) }
            HAT -> { path(.06f, .74f, .94f, .74f); path(.24f, .74f, .3f, .3f, .7f, .3f, .76f, .74f) }
            PAW -> {
                drawOval(c, Offset(w * .28f, w * .5f), Size(w * .44f, w * .36f), style = st)
                dot(.2f, .4f, .08f); dot(.38f, .22f, .08f); dot(.62f, .22f, .08f); dot(.8f, .4f, .08f)
            }
            LIST -> { line(.3f, .26f, .9f, .26f); line(.3f, .5f, .9f, .5f); line(.3f, .74f, .9f, .74f); dot(.1f, .26f); dot(.1f, .5f); dot(.1f, .74f) }
        }
    }
}

/** Ícone desenhado num bloco com a cor a ~14%. */
@Composable
fun PicBlock(pic: Pic, tint: Color, size: Dp = 32.dp, modifier: Modifier = Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(size).background(tint.copy(alpha = .14f), Shapes.s)) {
        Canvas(Modifier.size(size * .52f)) { pic.draw(this, tint) }
    }
}

/** Título pequeno em maiúsculas em cima de cada grupo. */
@Composable
fun GroupTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = Type.overline.themed(),
        color = Ink.secondary,
        modifier = modifier.padding(start = Space.xs, top = Space.l + Space.xs, bottom = Space.s),
    )
}

/** Grupo de linhas num cartão, com divisória fina entre elas. */
@Composable
fun SettingsGroup(title: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth()) {
        title?.let { GroupTitle(it) }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(Shapes.l)
                .background(Surfaces.card)
                .border(1.dp, Surfaces.border, Shapes.l),
            content = content,
        )
    }
}

@Composable
fun RowDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 56.dp).height(1.dp).background(Surfaces.border))
}

/**
 * Linha padrão: ícone em bloco colorido, título, descrição curta e o controle à direita.
 * [id] liga a linha à busca (a busca rola até ela e pisca).
 */
@Composable
fun SettingRow(
    pic: Pic,
    tint: Color,
    title: String,
    hint: String?,
    modifier: Modifier = Modifier,
    id: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(if (id != null) Modifier.settingAnchor(id) else Modifier)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .heightIn(min = 60.dp)
            .padding(horizontal = Space.m, vertical = Space.s + 2.dp),
    ) {
        PicBlock(pic, tint)
        Spacer(Modifier.width(Space.m))
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.body.themed(), color = Ink.primary.copy(alpha = if (enabled) 1f else .5f))
            if (!hint.isNullOrBlank()) Text(hint, style = Type.caption.themed(), color = Ink.secondary)
        }
        if (trailing != null) {
            Spacer(Modifier.width(Space.s))
            trailing()
        }
    }
}

/** Linha do catálogo com chave à direita. */
@Composable
fun SwitchItem(id: String, pic: Pic, tint: Color, accent: Color, value: Boolean, hint: String? = null, onToggle: (Boolean) -> Unit) {
    val item = SettingsCatalog[id]
    SettingRow(pic, tint, item.title, hint ?: item.hint, id = id, onClick = { onToggle(!value) }) {
        SettingsSwitch(value, accent, onToggle)
    }
}

@Composable
fun SettingsSwitch(value: Boolean, accent: Color, onToggle: (Boolean) -> Unit) {
    val onAccent = if (accent.luminance() > .5f) Ink.onAccent else Color.White
    Switch(
        value,
        onCheckedChange = onToggle,
        colors = SwitchDefaults.colors(
            checkedTrackColor = accent,
            checkedThumbColor = onAccent,
            checkedBorderColor = accent,
            uncheckedTrackColor = Surfaces.raised,
            uncheckedThumbColor = Ink.secondary,
            uncheckedBorderColor = Surfaces.border,
        ),
    )
}

/** Linha do catálogo que abre algo (seta) ou mostra um valor à direita. */
@Composable
fun NavItem(id: String, pic: Pic, tint: Color, value: String? = null, hint: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val item = SettingsCatalog[id]
    SettingRow(pic, tint, item.title, hint ?: item.hint, id = id, enabled = enabled, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            value?.let { Text(it, style = Type.caption.themed(), color = Ink.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 120.dp)) }
            Chevron()
        }
    }
}

@Composable
fun Chevron(color: Color = Ink.secondary) {
    Canvas(Modifier.padding(start = Space.xs).size(14.dp)) {
        val w = size.width
        drawLine(color, Offset(w * .36f, w * .18f), Offset(w * .68f, w * .5f), w * .12f, StrokeCap.Round)
        drawLine(color, Offset(w * .68f, w * .5f), Offset(w * .36f, w * .82f), w * .12f, StrokeCap.Round)
    }
}

/** Conteúdo livre dentro do cartão do grupo (seletores, campos, listas curtas), com o respiro das linhas. */
@Composable
fun GroupBlock(modifier: Modifier = Modifier, id: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .then(if (id != null) Modifier.settingAnchor(id) else Modifier)
            .padding(horizontal = Space.m, vertical = Space.m),
        verticalArrangement = Arrangement.spacedBy(Space.s),
        content = content,
    )
}

// ---- busca: rolar até a opção e piscar ----

/** Onde cada opção está dentro da página que rola; a busca pede uma e a página rola até ela. */
class SettingAnchors {
    internal val positions = mutableStateMapOf<String, Float>()
    var contentTop by mutableStateOf(0f)
    var highlight by mutableStateOf<String?>(null)
}

val LocalSettingAnchors = compositionLocalOf<SettingAnchors?> { null }

fun Modifier.settingAnchor(id: String): Modifier = composed {
    val anchors = LocalSettingAnchors.current ?: return@composed this
    val flash = remember { Animatable(0f) }
    LaunchedEffect(anchors.highlight) {
        if (anchors.highlight == id) {
            flash.snapTo(.22f)
            flash.animateTo(0f, tween(1600))
        }
    }
    this
        .onGloballyPositioned { anchors.positions[id] = it.positionInRoot().y }
        .background(Ink.primary.copy(alpha = flash.value))
}

/** Página que rola: a opção pedida pela busca é trazida para perto do topo. */
@Composable
fun AnchoredColumn(scroll: ScrollState, target: String?, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val anchors = remember { SettingAnchors() }
    val margin = with(LocalDensity.current) { 96.dp.toPx() }
    LaunchedEffect(target) {
        if (target == null) return@LaunchedEffect
        // espera a linha ser posta na tela
        var tries = 0
        while (anchors.positions[target] == null && tries < 30) { kotlinx.coroutines.delay(16); tries++ }
        val y = anchors.positions[target] ?: return@LaunchedEffect
        val offset = y - anchors.contentTop
        scroll.animateScrollTo((offset - margin).toInt().coerceAtLeast(0))
        anchors.highlight = target
    }
    CompositionLocalProvider(LocalSettingAnchors provides anchors) {
        Column(
            modifier.onGloballyPositioned { anchors.contentTop = it.positionInRoot().y },
            content = content,
        )
    }
}
