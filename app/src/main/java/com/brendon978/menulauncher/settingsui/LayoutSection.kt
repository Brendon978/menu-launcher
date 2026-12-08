package com.brendon978.menulauncher.settingsui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.home.IconFrame
import com.brendon978.menulauncher.home.clock.ClockFace
import com.brendon978.menulauncher.home.clock.ClockTime
import com.brendon978.menulauncher.home.clock.FitWidth
import com.brendon978.menulauncher.home.iconBoxSize
import com.brendon978.menulauncher.home.iconGlyphSize
import com.brendon978.menulauncher.settings.IconStyle
import com.brendon978.menulauncher.settings.ClockAlignH
import com.brendon978.menulauncher.settings.ClockAlignV
import com.brendon978.menulauncher.settings.clockAxes
import com.brendon978.menulauncher.settings.effectiveClockAlignH
import com.brendon978.menulauncher.settings.effectiveClockAlignV
import com.brendon978.menulauncher.settings.LauncherFont
import com.brendon978.menulauncher.ui.Glyph
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.family
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.brendon978.menulauncher.settings.ClockStyle
import com.brendon978.menulauncher.settings.HomeMode
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.PANEL_OPACITY_MAX
import com.brendon978.menulauncher.settings.PANEL_OPACITY_MIN
import com.brendon978.menulauncher.settings.PanelSide
import com.brendon978.menulauncher.settings.Preset
import com.brendon978.menulauncher.settings.clampPanelOpacity
import com.brendon978.menulauncher.settings.currentPreset
import com.brendon978.menulauncher.settings.effectiveClock

private val CARD_BG = com.brendon978.menulauncher.ui.Surfaces.card

/** Carrossel com os layouts; cada cartão tem uma miniatura desenhada do layout. */
@Composable
internal fun LayoutPicker(settings: LauncherSettings, color: Color, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val state = rememberLazyListState()
    // abre já mostrando o escolhido
    LaunchedEffect(Unit) { state.scrollToItem((settings.mode.ordinal - 1).coerceAtLeast(0)) }
    LazyRow(state = state, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(HomeMode.entries) { mode ->
            val sel = settings.mode == mode
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(104.dp)
                    .background(if (sel) Color.White.copy(alpha = .08f) else CARD_BG, RoundedCornerShape(16.dp))
                    .border(if (sel) 2.dp else 1.dp, Color.White.copy(alpha = if (sel) .9f else .12f), RoundedCornerShape(16.dp))
                    .clickable { onChange { it.copy(mode = mode) } }
                    .padding(10.dp),
            ) {
                LayoutThumb(mode, color, settings.panelSide, settings.panelOpacity, Modifier.width(72.dp).height(132.dp))
                Spacer(Modifier.height(8.dp))
                Text(mode.label, color = Color.White.copy(alpha = if (sel) 1f else .75f), fontSize = 13.sp)
            }
        }
    }
}

/** A hora das prévias. */
internal val PREVIEW_TIME = ClockTime(8, 23)

/** Cartão de opção dos seletores: fundo de cartão, borda forte quando escolhido. */
@Composable
private fun OptionCard(selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, accent: Color = Color.White, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .background(if (selected) Color.White.copy(alpha = .08f) else CARD_BG, shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent.copy(alpha = .9f) else Color.White.copy(alpha = .12f), shape)
            .clip(shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        content = content,
    )
}

@Composable
private fun OptionLabel(text: String, selected: Boolean) {
    Text(text, color = Color.White.copy(alpha = if (selected) 1f else .7f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

/**
 * Todos os relógios em grade de três, cada um com a prévia na hora [time] (o Estilo faz ela andar, para cada
 * estilo mostrar a própria animação). No Console ele é sempre mono.
 */
@Composable
internal fun ClockPicker(
    settings: LauncherSettings,
    color: Color,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    time: ClockTime = PREVIEW_TIME,
    animate: Boolean = false,
) {
    if (settings.mode == HomeMode.CONSOLE) {
        Text("No Console o relógio é sempre mono.", color = Color.White.copy(alpha = .5f), fontSize = 12.sp)
        return
    }
    val current = settings.effectiveClock()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ClockStyle.entries.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { style ->
                    val sel = current == style
                    OptionCard(sel, onClick = { onChange { it.copy(clockStyle = style) } }, modifier = Modifier.weight(1f).height(92.dp)) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            ClockFace(time, style, color, size = 18.sp, animate = animate, centered = true)
                        }
                        OptionLabel(style.label, sel)
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Fonte do relógio: a própria de cada estilo ou uma das embutidas. No Console só a mono vale. */
@Composable
internal fun ClockFontPicker(settings: LauncherSettings, color: Color, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val options = listOf<LauncherFont?>(null) + LauncherFont.entries.filter { settings.mode != HomeMode.CONSOLE || it.mono }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { font ->
            val sel = settings.clockFont == font
            OptionCard(sel, onClick = { onChange { it.copy(clockFont = font) } }, modifier = Modifier.width(96.dp).height(84.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (font == null) {
                        Text("Aa", color = color, fontSize = 22.sp, fontWeight = FontWeight.Light)
                    } else {
                        FitWidth { Text("08:23", color = color, fontSize = 22.sp, fontFamily = font.family, maxLines = 1, softWrap = false) }
                    }
                }
                OptionLabel(font?.label ?: "Do estilo", sel)
            }
        }
    }
}

/** Fonte dos nomes, da busca e dos menus: a do sistema ou uma das que servem para texto. */
@Composable
internal fun AppFontPicker(settings: LauncherSettings, color: Color, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val options = listOf<LauncherFont?>(null) + LauncherFont.entries.filter { it.text }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(options) { font ->
            val sel = settings.appFont == font
            val family = font?.family ?: FontFamily.Default
            OptionCard(sel, onClick = { onChange { it.copy(appFont = font) } }, modifier = Modifier.width(96.dp).height(84.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FitWidth { Text("Aa", color = color, fontSize = 24.sp, fontFamily = family, maxLines = 1, softWrap = false) }
                }
                Text(
                    font?.label ?: "Sistema",
                    color = Color.White.copy(alpha = if (sel) 1f else .7f), fontSize = 11.sp, fontFamily = family,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Contorno, bloco arredondado ou bloco cheio, com três ícones de amostra. */
@Composable
internal fun IconStylePicker(settings: LauncherSettings, color: Color, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconStyle.entries.forEach { style ->
            val sel = settings.iconStyle == style
            OptionCard(sel, onClick = { onChange { it.copy(iconStyle = style) } }, modifier = Modifier.weight(1f).height(84.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    listOf(Glyph.PERSON, Glyph.IMAGE, Glyph.GLOBE).forEach { g ->
                        val box = iconBoxSize(20.dp, style)
                        IconFrame(color, box, style) {
                            Canvas(Modifier.size(iconGlyphSize(20.dp, style) * .8f)) { g.draw(this, if (style == IconStyle.SOLID) Ink.onAccent else color) }
                        }
                    }
                }
                OptionLabel(style.label, sel)
            }
        }
    }
}

/**
 * Posição do relógio: grade 3x3 de miniaturas de tela (3x1 quando o layout só aceita o lado).
 * Some nos layouts em que o relógio é preso (Painel, Console).
 */
@Composable
internal fun ClockPositionPicker(settings: LauncherSettings, color: Color, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val axes = clockAxes(settings.mode)
    if (!axes.any) return
    val curH = settings.effectiveClockAlignH()
    val curV = settings.effectiveClockAlignV()
    val rows = if (axes.vertical) ClockAlignV.entries else listOf(curV)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { v ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ClockAlignH.entries.forEach { h ->
                    val sel = curH == h && curV == v
                    OptionCard(
                        sel,
                        onClick = { onChange { it.copy(clockAlignH = h, clockAlignV = if (axes.vertical) v else it.clockAlignV) } },
                        modifier = Modifier.weight(1f).height(if (axes.vertical) 88.dp else 84.dp),
                    ) {
                        ClockSpotThumb(h, v, color, Modifier.weight(1f).width(34.dp).padding(vertical = 2.dp))
                        // na grade 3x3 o nome fica embaixo, uma vez só (não cabe em cada cartão)
                        if (!axes.vertical) OptionLabel(h.label, sel)
                    }
                }
            }
        }
        if (axes.vertical) Text("${curV.label} · ${curH.label.lowercase()}", color = Color.White.copy(alpha = .55f), fontSize = 12.sp)
    }
}

/** Miniatura de tela com o bloco do relógio (hora + data) na posição e a lista embaixo. */
@Composable
private fun ClockSpotThumb(h: ClockAlignH, v: ClockAlignV, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val ht = size.height
        val u = w / 20f
        drawRoundRect(Color(0xFF26262C), cornerRadius = CornerRadius(w * .14f))
        drawRoundRect(Color.White.copy(alpha = .14f), cornerRadius = CornerRadius(w * .14f), style = Stroke(1.dp.toPx()))
        // a lista de apps, sempre no pé
        for (i in 0 until 3) bar(color.copy(alpha = .3f), u * 3f, ht * .72f + i * u * 2.2f, w * .5f, u * .9f)
        val bw = w * .44f
        val bh = u * 4.2f
        val x = when (h) {
            ClockAlignH.START -> u * 3f
            ClockAlignH.CENTER -> (w - bw) / 2
            ClockAlignH.END -> w - u * 3f - bw
        }
        val y = when (v) {
            ClockAlignV.TOP -> ht * .08f
            ClockAlignV.UPPER_THIRD -> ht / 3 - bh / 2
            ClockAlignV.CENTER -> ht * .48f - bh / 2
        }
        bar(color, x, y, bw, u * 2.2f)
        bar(color.copy(alpha = .5f), x + (if (h == ClockAlignH.END) bw * .35f else if (h == ClockAlignH.CENTER) bw * .17f else 0f), y + u * 3f, bw * .65f, u * .8f)
    }
}

/** Lado e opacidade da faixa: só aparecem no modo Painel. */
@Composable
internal fun PanelOptions(settings: LauncherSettings, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    Text("Lado do painel", color = Color.White.copy(alpha = .75f), fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
    // mesmo cartão dos seletores de layout e relógio
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PanelSide.entries.forEach { side ->
            val sel = settings.panelSide == side
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .background(if (sel) Color.White.copy(alpha = .08f) else CARD_BG, RoundedCornerShape(14.dp))
                    .border(if (sel) 2.dp else 1.dp, Color.White.copy(alpha = if (sel) .9f else .12f), RoundedCornerShape(14.dp))
                    .clickable { onChange { it.copy(panelSide = side) } },
            ) {
                Text(side.label, color = Color.White.copy(alpha = if (sel) 1f else .7f), fontSize = 13.sp)
            }
        }
    }
    Text(
        "Opacidade do painel: ${(settings.panelOpacity * 100).toInt()}%",
        color = Color.White.copy(alpha = .75f), fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp),
    )
    Slider(
        value = settings.panelOpacity,
        onValueChange = { v -> onChange { it.copy(panelOpacity = clampPanelOpacity(v)) } },
        valueRange = PANEL_OPACITY_MIN..PANEL_OPACITY_MAX,
    )
}

/** Temas prontos: um toque troca layout, cor, relógio, fontes e ícones. */
@Composable
internal fun PresetRow(settings: LauncherSettings, onApply: (Preset) -> Unit) {
    val current = currentPreset(settings)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(Preset.entries) { p ->
            val sel = current == p
            val c = Color(p.color)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(84.dp)
                    .background(if (sel) Color.White.copy(alpha = .08f) else CARD_BG, RoundedCornerShape(14.dp))
                    .border(if (sel) 2.dp else 1.dp, if (sel) c else Color.White.copy(alpha = .12f), RoundedCornerShape(14.dp))
                    .clickable { onApply(p) }
                    .padding(vertical = 10.dp),
            ) {
                LayoutThumb(p.mode, c, PanelSide.LEFT, .75f, Modifier.width(34.dp).height(60.dp))
                Spacer(Modifier.height(6.dp))
                Text(p.label, color = Color.White, fontSize = 13.sp, fontFamily = p.appFont?.family)
                Text(p.mode.label, color = c.copy(alpha = .8f), fontSize = 10.sp, fontFamily = if (p.mode == HomeMode.CONSOLE) FontFamily.Monospace else null)
            }
        }
    }
}

/** Miniatura de um layout, desenhada à mão: tela escura, relógio, lista e o que cada layout tem de próprio. */
@Composable
internal fun LayoutThumb(mode: HomeMode, color: Color, side: PanelSide, opacity: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val r = w * .12f
        drawRoundRect(Color(0xFF26262C), cornerRadius = CornerRadius(r))
        // um "papel de parede" bem leve, para o painel translúcido ter o que mostrar
        drawCircle(color.copy(alpha = .10f), w * .55f, Offset(w * .85f, h * .35f))
        drawRoundRect(Color.White.copy(alpha = .14f), cornerRadius = CornerRadius(r), style = Stroke(1.dp.toPx()))
        val u = w / 20f
        when (mode) {
            HomeMode.ONE_HAND -> {
                bar(color, u * 2.5f, h * .1f, w * .42f, u * 1.6f)
                bar(color.copy(alpha = .5f), u * 2.5f, h * .1f + u * 2.6f, w * .3f, u * .7f)
                for (i in 0 until 4) row(color, u * 2.5f, h * .62f + i * u * 2.6f, w * .5f, u, icon = true)
                for (i in 0 until 9) drawCircle(color.copy(alpha = .55f), u * .35f, Offset(w - u * 2.2f, h * .52f + i * u * 1.25f))
            }
            HomeMode.GRID -> {
                bar(color, u * 2.5f, h * .1f, w * .42f, u * 1.6f)
                for (row in 0 until 4) for (col in 0 until 4) {
                    drawCircle(color, u * .9f, Offset(u * 3.5f + col * u * 4.4f, h * .32f + row * u * 4.2f), style = Stroke(u * .3f))
                }
                drawRoundRect(color.copy(alpha = .45f), Offset(u * 2f, h - u * 4.5f), Size(w - u * 4f, u * 2.2f), CornerRadius(u * 1.1f), style = Stroke(u * .25f))
            }
            HomeMode.PANEL -> {
                val pw = w * .52f
                val px = if (side == PanelSide.LEFT) u * 1.2f else w - u * 1.2f - pw
                val top = u * 1.6f
                drawRoundRect(Color(0xFF0D0D10).copy(alpha = opacity), Offset(px, top), Size(pw, h - top * 2), CornerRadius(u * 2f))
                drawRoundRect(Color.White.copy(alpha = .12f), Offset(px, top), Size(pw, h - top * 2), CornerRadius(u * 2f), style = Stroke(u * .2f))
                val ix = px + u * 1.2f
                val iw = pw - u * 2.4f
                drawRoundRect(Color.White.copy(alpha = .3f), Offset(ix, top + u * 1.2f), Size(iw, h * .2f), CornerRadius(u * 1.2f), style = Stroke(u * .2f))
                bar(color, ix + u, top + u * 2.4f, iw * .45f, u * 1.6f)
                bar(Color.White, ix + u, top + u * 4.6f, iw * .45f, u * 1.6f)
                drawRoundRect(color.copy(alpha = .6f), Offset(ix, top + h * .2f + u * 2.4f), Size(iw, u * 1.8f), CornerRadius(u), style = Stroke(u * .2f))
                for (i in 0 until 5) row(color, ix, top + h * .38f + i * u * 2.6f, iw * .8f, u * .9f, icon = true)
            }
            HomeMode.MINIMAL -> {
                drawLine(color, Offset(w * .3f, h * .14f), Offset(w * .7f, h * .14f), u * 1.1f)
                bar(color.copy(alpha = .45f), w * .38f, h * .14f + u * 1.8f, w * .24f, u * .5f)
                for (i in 0 until 4) bar(color, u * 3f, h * .58f + i * u * 3.2f, w * (.55f - (i % 2) * .12f), u * 1.2f)
                bar(color.copy(alpha = .35f), u * 3f, h - u * 3.5f, w * .2f, u * .5f)
            }
            HomeMode.CONSOLE -> {
                bar(color.copy(alpha = .55f), u * 2f, h * .08f, w * .6f, u * .6f)
                bar(color, u * 2f, h * .08f + u * 1.8f, w * .4f, u * 1.4f)
                for (i in 0 until 5) {
                    val y = h * .5f + i * u * 2.4f
                    chevron(color.copy(alpha = .6f), u * 2f, y, u * .9f)
                    bar(color, u * 4f, y - u * .35f, w * (.45f - (i % 3) * .08f), u * .7f)
                }
                bar(color.copy(alpha = .55f), u * 2f, h - u * 4f, w * .4f, u * .6f)
                drawRect(color, Offset(u * 2f + w * .43f, h - u * 4.6f), Size(u * 1f, u * 1.8f))
            }
        }
    }
}

private fun DrawScope.bar(c: Color, x: Float, y: Float, len: Float, thick: Float) {
    drawRoundRect(c, Offset(x, y), Size(len, thick), CornerRadius(thick / 2))
}

private fun DrawScope.row(c: Color, x: Float, y: Float, len: Float, u: Float, icon: Boolean) {
    if (icon) drawCircle(c, u * .75f, Offset(x + u * .75f, y + u * .4f), style = Stroke(u * .28f))
    bar(c.copy(alpha = .85f), x + u * 2.4f, y, len - u * 2.4f, u * .8f)
}

private fun DrawScope.chevron(c: Color, x: Float, y: Float, s: Float) {
    drawLine(c, Offset(x, y - s * .5f), Offset(x + s * .6f, y), s * .3f, StrokeCap.Round)
    drawLine(c, Offset(x + s * .6f, y), Offset(x, y + s * .5f), s * .3f, StrokeCap.Round)
}
