package com.brendon978.menulauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Alça das folhas: um traço curto e discreto. */
@Composable
fun SheetHandle() {
    Box(
        Modifier
            .padding(top = Space.m, bottom = Space.s)
            .size(36.dp, 4.dp)
            .background(Ink.secondary.copy(alpha = .4f), Shapes.s),
    )
}

/** Cabeçalho de folha: ícone (opcional) em bloco, título e uma linha de apoio. */
@Composable
fun SheetHeader(title: String, subtitle: String? = null, accent: Color = Ink.primary, leading: (@Composable () -> Unit)? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = Space.xl, vertical = Space.s),
    ) {
        if (leading != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(48.dp).background(Surfaces.raised, Shapes.m).border(1.dp, Surfaces.border, Shapes.m),
            ) { leading() }
            Spacer(Modifier.width(Space.m + Space.xs))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = Type.title.themed(), color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
            subtitle?.let { Text(it, style = Type.caption.themed(), color = Ink.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}

/** Grupo de linhas num cartão elevado, com respiro igual dos lados. */
@Composable
fun SheetGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Space.l)
            .clip(Shapes.l)
            .background(Surfaces.raised)
            .border(1.dp, Surfaces.border, Shapes.l)
            .padding(vertical = Space.xs),
    ) { content() }
}

/** Linha de ação: ícone desenhado num bloco, texto; [danger] pinta de vermelho suave (desinstalar). */
@Composable
fun ActionRow(text: String, glyph: Glyph, danger: Boolean = false, onClick: () -> Unit) {
    val tint = if (danger) Color(0xFFFF6B6B) else Ink.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = Space.m, vertical = Space.xs + 2.dp),
    ) {
        GlyphBlock(glyph, tint, 36.dp)
        Spacer(Modifier.width(Space.m + Space.xs))
        Text(text, style = Type.body.themed(), color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Ícone desenhado num bloco arredondado: o mesmo formato em folha, busca e atalhos. */
@Composable
fun GlyphBlock(glyph: Glyph, tint: Color, size: Dp, background: Color = tint.copy(alpha = .1f), modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size).background(background, Shapes.s),
    ) {
        Canvas(Modifier.size(size * .5f)) { glyph.draw(this, tint) }
    }
}

/** Ícones de traço usados nos menus (desenhados, sem arquivo). */
enum class Glyph {
    STAR, STAR_OFF, IMAGE, PENCIL, EYE, EYE_OFF, FOLDER, FOLDER_OUT, INFO, TRASH, PERSON, GEAR, GLOBE, EQUALS, SEARCH;

    fun draw(scope: DrawScope, c: Color) = with(scope) {
        val w = size.width
        val st = Stroke(w * .1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(c, Offset(w * x1, w * y1), Offset(w * x2, w * y2), w * .1f, StrokeCap.Round)
        when (this@Glyph) {
            STAR, STAR_OFF -> {
                val p = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) .48f else .2f
                    val a = Math.toRadians(-90.0 + i * 36.0)
                    val x = w * (.5f + r * Math.cos(a).toFloat())
                    val y = w * (.54f + r * Math.sin(a).toFloat())
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, c, style = st)
                if (this@Glyph == STAR_OFF) line(.08f, .08f, .92f, .92f)
            }
            IMAGE -> {
                drawRoundRect(c, Offset(w * .06f, w * .14f), Size(w * .88f, w * .72f), CornerRadius(w * .14f), style = st)
                drawCircle(c, w * .08f, Offset(w * .34f, w * .38f))
                drawPath(Path().apply { moveTo(w * .12f, w * .78f); lineTo(w * .42f, w * .5f); lineTo(w * .62f, w * .66f); lineTo(w * .74f, w * .56f); lineTo(w * .9f, w * .72f) }, c, style = st)
            }
            PENCIL -> {
                drawPath(Path().apply { moveTo(w * .14f, w * .86f); lineTo(w * .2f, w * .62f); lineTo(w * .68f, w * .14f); lineTo(w * .86f, w * .32f); lineTo(w * .38f, w * .8f); close() }, c, style = st)
                line(.58f, .24f, .76f, .42f)
            }
            EYE, EYE_OFF -> {
                drawPath(Path().apply { moveTo(w * .04f, w * .5f); quadraticTo(w * .5f, w * .02f, w * .96f, w * .5f); quadraticTo(w * .5f, w * .98f, w * .04f, w * .5f) }, c, style = st)
                drawCircle(c, w * .14f, Offset(w * .5f, w * .5f), style = st)
                if (this@Glyph == EYE_OFF) line(.12f, .12f, .88f, .88f)
            }
            FOLDER, FOLDER_OUT -> {
                drawPath(Path().apply {
                    moveTo(w * .06f, w * .24f); lineTo(w * .38f, w * .24f); lineTo(w * .46f, w * .34f); lineTo(w * .94f, w * .34f)
                    lineTo(w * .94f, w * .82f); lineTo(w * .06f, w * .82f); close()
                }, c, style = st)
                if (this@Glyph == FOLDER_OUT) { line(.36f, .58f, .64f, .58f) } else { line(.5f, .46f, .5f, .7f); line(.38f, .58f, .62f, .58f) }
            }
            INFO -> {
                drawCircle(c, w * .44f, Offset(w * .5f, w * .5f), style = st)
                line(.5f, .46f, .5f, .72f)
                drawCircle(c, w * .06f, Offset(w * .5f, w * .3f))
            }
            TRASH -> {
                line(.1f, .24f, .9f, .24f)
                drawPath(Path().apply { moveTo(w * .38f, w * .24f); lineTo(w * .42f, w * .1f); lineTo(w * .58f, w * .1f); lineTo(w * .62f, w * .24f) }, c, style = st)
                drawPath(Path().apply { moveTo(w * .2f, w * .24f); lineTo(w * .26f, w * .9f); lineTo(w * .74f, w * .9f); lineTo(w * .8f, w * .24f) }, c, style = st)
            }
            PERSON -> {
                drawCircle(c, w * .18f, Offset(w * .5f, w * .3f), style = st)
                drawArc(c, 180f, 180f, false, Offset(w * .14f, w * .58f), Size(w * .72f, w * .6f), style = st)
            }
            GEAR -> {
                drawCircle(c, w * .16f, Offset(w * .5f, w * .5f), style = st)
                drawCircle(c, w * .34f, Offset(w * .5f, w * .5f), style = st)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val cx = .5f + .42f * Math.cos(a).toFloat()
                    val cy = .5f + .42f * Math.sin(a).toFloat()
                    line(.5f + .34f * Math.cos(a).toFloat(), .5f + .34f * Math.sin(a).toFloat(), cx, cy)
                }
            }
            GLOBE -> {
                drawCircle(c, w * .44f, Offset(w / 2, w / 2), style = st)
                drawOval(c, Offset(w * .3f, w * .06f), Size(w * .4f, w * .88f), style = st)
                line(.06f, .5f, .94f, .5f)
            }
            EQUALS -> { line(.18f, .38f, .82f, .38f); line(.18f, .62f, .82f, .62f) }
            SEARCH -> {
                drawCircle(c, w * .3f, Offset(w * .42f, w * .42f), style = st)
                line(.66f, .66f, .9f, .9f)
            }
        }
    }
}
