package com.brendon978.menulauncher.home

import com.brendon978.menulauncher.ui.Motion
import androidx.compose.animation.togetherWith

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.LetterIndex
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.pet.petObstacle
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.PanelSide
import com.brendon978.menulauncher.settings.effectiveClock
import java.text.SimpleDateFormat
import java.util.Date

/**
 * Painel: uma faixa de vidro escuro encostada numa borda, com relógio em bloco, busca e favoritos.
 * O resto da tela fica para o papel de parede (e para o Glitch passear).
 * Segurar "Favoritos" (ou tocar em A–Z) abre as letras; [resetSignal] volta para os favoritos.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PanelMode(
    apps: List<AppEntry>,
    settings: LauncherSettings,
    strokeColor: Int,
    renderer: IconRenderer,
    resetSignal: Int,
    screenTime: String?,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onSearch: () -> Unit,
    onNoteChange: (String) -> Unit,
    musicSlotTop: @Composable () -> Unit,
    musicSlotBottom: @Composable () -> Unit,
) {
    val color = Color(strokeColor)
    val lists = rememberHomeLists(apps, settings)
    var selected by rememberSaveable { mutableStateOf(LetterIndex.STAR) }
    var picking by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(resetSignal) { selected = LetterIndex.STAR; picking = false }
    val shown = if (selected == LetterIndex.STAR) lists.favorites else lists.groups[selected].orEmpty()
    val shape = RoundedCornerShape(26.dp)
    val now = rememberNow()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // ~45% da largura, mas nunca tão estreito que o relógio e os nomes não caibam
        val width = maxOf(maxWidth * 0.47f, 190.dp).coerceAtMost(maxWidth - 24.dp)
        Column(
            Modifier
                .align(if (settings.panelSide == PanelSide.LEFT) Alignment.CenterStart else Alignment.CenterEnd)
                .padding(horizontal = 12.dp, vertical = 14.dp)
                .width(width)
                .fillMaxHeight()
                .petObstacle("painel")
                // sombra centrada: a do sistema vem deslocada e aparece através do vidro
                .dropShadow(shape, Shadow(radius = 22.dp, color = Color.Black.copy(alpha = .45f)))
                .clip(shape)
                .background(Color(0xFF0D0D10).copy(alpha = settings.panelOpacity))
                .dotTexture(Color.White.copy(alpha = 0.035f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), shape)
                .padding(14.dp),
        ) {
            // relógio em bloco
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                ClockText(now, settings.effectiveClock(), color, modifier = Modifier.clockGestures(), stacked = true)
                Spacer(Modifier.height(6.dp))
                val (weekday, day) = remember(now) { panelDate(now) }
                Text(weekday, color = Color.White.copy(alpha = .85f), fontSize = 11.sp, letterSpacing = 0.22.em, fontWeight = FontWeight.Medium)
                Text(day, color = color.copy(alpha = .8f), fontSize = 11.sp, letterSpacing = 0.22.em)
                screenTime?.let { Text(it, color = color.copy(alpha = 0.55f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp).petObstacle("tempo-tela")) }
                if (settings.showNextEvent) NextEventLine(now, color, maxWidth = width, style = TextStyle(fontSize = 12.sp))
            }
            Spacer(Modifier.height(12.dp))
            PanelSearch(color, onSearch)
            if (settings.showQuickActions) QuickActions(color, settings.quickActions, compact = true)
            if (settings.showNote) QuickNote(settings.noteText, color, onNoteChange)
            if (settings.showContacts && settings.contactShortcuts.isNotEmpty()) {
                Box(Modifier.horizontalScroll(rememberScrollState())) { ContactShortcutsRow(settings.contactShortcuts, color) }
            }
            Box(Modifier.padding(top = 4.dp)) { musicSlotTop() }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) {
                val header = when {
                    selected == LetterIndex.STAR -> "FAVORITOS"
                    shown.isEmpty() -> "$selected · NENHUM"
                    else -> "LETRA $selected"
                }
                Text(
                    header,
                    color = color.copy(alpha = .6f),
                    fontSize = 11.sp,
                    letterSpacing = 0.18.em,
                    modifier = Modifier.weight(1f).combinedClickable(onClick = { if (selected != LetterIndex.STAR) selected = LetterIndex.STAR }, onLongClick = { picking = !picking }),
                )
                Text(
                    if (picking) "fechar" else "A–Z",
                    color = color.copy(alpha = .45f),
                    fontSize = 11.sp,
                    modifier = Modifier.clickable { picking = !picking }.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
            // abrir e fechar as letras: esmaece e a altura acompanha, sem pulo
            androidx.compose.animation.AnimatedContent(
                targetState = picking,
                transitionSpec = {
                    androidx.compose.animation.fadeIn(Motion.fade()) togetherWith androidx.compose.animation.fadeOut(Motion.fade(Motion.SHORT)) using
                        androidx.compose.animation.SizeTransform { _, _ -> Motion.spring() }
                },
                label = "letras",
            ) { open ->
                if (open) {
                    LetterGrid(selected, lists.groups.keys, color, onSelect = { selected = it; picking = false }, modifier = Modifier.padding(bottom = 6.dp))
                } else if (selected == LetterIndex.STAR && lists.mostUsed.isNotEmpty()) {
                    MostUsedIcons(lists.mostUsed, settings, strokeColor, renderer, onLaunch, onAppLongPress, modifier = Modifier.padding(vertical = 6.dp))
                }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                itemsIndexed(shown, key = { _, it -> it.key.encode() }) { i, entry ->
                    AppRow(
                        entry = entry,
                        override = settings.iconOverrides[entry.key],
                        color = strokeColor,
                        renderer = renderer,
                        onClick = { onLaunch(entry) },
                        onLongClick = { onAppLongPress(entry) },
                        tracksBadge = true,
                        onSwipe = if (settings.swipeAppActions) ({ onAppLongPress(entry) }) else null,
                        modifier = Modifier.animateItem(fadeInSpec = Motion.fade(Motion.SHORT), placementSpec = Motion.offset, fadeOutSpec = Motion.fade(Motion.SHORT)).cascadeIn(i, resetSignal),
                    )
                }
                if (selected == LetterIndex.STAR) item(key = "adicionar") { AddFavoritesLine(color, Modifier.padding(start = 4.dp)) }
            }
            musicSlotBottom()
        }
    }
}

/** "SEGUNDA" e "8 DEZ 2026". */
private fun panelDate(now: Long): Pair<String, String> {
    val d = Date(now)
    val weekday = SimpleDateFormat("EEEE", PT_BR).format(d).substringBefore('-').uppercase(PT_BR)
    val day = SimpleDateFormat("d MMM yyyy", PT_BR).format(d).replace(".", "").uppercase(PT_BR)
    return weekday to day
}

/** Busca em pílula de contorno, só para abrir o buscador. */
@Composable
private fun PanelSearch(color: Color, onSearch: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .border(1.dp, color.copy(alpha = .45f), shape)
            .clickable(onClickLabel = "Buscar app", onClick = onSearch)
            .padding(horizontal = 14.dp),
    ) {
        Canvas(Modifier.size(14.dp)) {
            val w = size.width
            val c = color.copy(alpha = .8f)
            drawCircle(c, radius = w * 0.33f, center = Offset(w * 0.42f, w * 0.42f), style = Stroke(w * .12f))
            drawLine(c, Offset(w * 0.67f, w * 0.67f), Offset(w * 0.92f, w * 0.92f), w * .12f, StrokeCap.Round)
        }
        Spacer(Modifier.width(10.dp))
        Text("BUSCAR", color = color.copy(alpha = .75f), fontSize = 12.sp, letterSpacing = 0.24.em)
    }
}

/** Textura sutil de pontos, para o vidro não ficar chapado. */
private fun Modifier.dotTexture(dot: Color): Modifier = drawBehind {
    val step = 7.dp.toPx()
    val r = 0.6.dp.toPx()
    var y = step / 2
    var row = 0
    while (y < size.height) {
        var x = if (row % 2 == 0) step / 2 else step
        while (x < size.width) {
            drawCircle(dot, r, Offset(x, y))
            x += step
        }
        y += step
        row++
    }
}
