package com.brendon978.menulauncher.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.pet.petArea
import com.brendon978.menulauncher.pet.petObstacle
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.effectiveClock
import com.brendon978.menulauncher.settings.effectiveClockAlignH
import com.brendon978.menulauncher.settings.effectiveClockAlignV
import com.brendon978.menulauncher.settings.ClockAlignH
import java.text.SimpleDateFormat
import java.util.Date

/**
 * Minimal: sem ícones. Relógio grande no topo, centralizado, e os favoritos como texto grande na metade de baixo.
 * Buscar: deslizar para cima (gesto do fundo) ou o "buscar" discreto no pé.
 */
@Composable
fun MinimalMode(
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
    val now = rememberNow()
    WithSoftShadow {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val half = maxHeight / 2
        // topo cheio (nota, contatos, música): a lista fica com o que sobrar, mas nunca some
        var topHeight by remember { mutableIntStateOf(0) }
        val topDp = with(LocalDensity.current) { topHeight.toDp() }
        val alignH = settings.effectiveClockAlignH()
        // o bloco desce até o terço ou o meio, mas para antes da lista (que guarda ao menos 120 dp + respiro)
        val top = rememberClockTop(settings.effectiveClockAlignV(), maxHeight, topDp, base = 40.dp, maxBottom = maxHeight - 144.dp)
        val listMax = minOf(half, (maxHeight - top - topDp - 24.dp).coerceAtLeast(120.dp))
        Column(
            horizontalAlignment = alignH.horizontal,
            modifier = Modifier
                .align(
                    when (alignH) {
                        ClockAlignH.START -> Alignment.TopStart
                        ClockAlignH.CENTER -> Alignment.TopCenter
                        ClockAlignH.END -> Alignment.TopEnd
                    },
                )
                .padding(top = top, start = 28.dp, end = 28.dp)
                .onSizeChanged { topHeight = it.height }
                .petObstacle("top"),
        ) {
            ClockText(now, settings.effectiveClock(), color, modifier = Modifier.clockGestures(), big = true, align = alignH)
            val date = remember(now) { SimpleDateFormat("EEEE, d 'de' MMMM", PT_BR).format(Date(now)) }
            Text(date, color = color.copy(alpha = .6f), fontSize = 14.sp, letterSpacing = 0.04.em)
            screenTime?.let { Text(it, color = color.copy(alpha = 0.45f), fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp).petObstacle("tempo-tela")) }
            if (settings.showNextEvent) NextEventLine(now, color, maxWidth = 260.dp)
            if (settings.showQuickActions) QuickActions(color, settings.quickActions)
            TopExtras(settings, color, onNoteChange)
            Box(Modifier.padding(top = 6.dp)) { musicSlotTop() }
        }

        Column(
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .heightIn(max = listMax)
                .padding(start = 32.dp, end = 32.dp, bottom = 10.dp)
                // a coluna é só referência (ele senta em cima); obstáculo é cada nome, justo
                .petArea("list"),
        ) {
            if (lists.mostUsed.isNotEmpty()) {
                // mesmo sem ícones na lista, os mais usados ficam como nomes pequenos numa linha
                Text(
                    lists.mostUsed.joinToString("  ·  ") { it.label },
                    color = color.copy(alpha = .5f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 12.dp).petObstacle("mais-usados"),
                )
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
                modifier = Modifier.weight(1f, fill = false),
            ) {
                itemsIndexed(lists.favorites, key = { _, it -> it.key.encode() }) { i, entry ->
                    Text(
                        entry.label,
                        color = color,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Light,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .cascadeIn(lists.favorites.size - 1 - i, resetSignal)
                            .appClick(entry, onLaunch, onAppLongPress)
                            .padding(vertical = 6.dp)
                            .petObstacle("app:${entry.key.encode()}"),
                    )
                }
                item(key = "adicionar") { AddFavoritesLine(color) }
            }
            Box(Modifier.petObstacle("musica-baixo")) { musicSlotBottom() }
            Text(
                "buscar",
                color = color.copy(alpha = .4f),
                fontSize = 13.sp,
                letterSpacing = 0.2.em,
                modifier = Modifier.padding(top = 14.dp).clickable(onClickLabel = "Buscar app", onClick = onSearch).padding(vertical = 8.dp, horizontal = 2.dp).petObstacle("buscar"),
            )
        }
    }
    }
}

/** Sombra suave atrás do texto: sem fundo nem ícone, ele some em papel de parede claro. */
internal val SOFT_TEXT_SHADOW = androidx.compose.ui.graphics.Shadow(Color.Black.copy(alpha = .5f), androidx.compose.ui.geometry.Offset(0f, 1f), blurRadius = 8f)

/** Todo texto daqui para dentro ganha a [SOFT_TEXT_SHADOW] (o relógio e a agenda também leem daqui). */
@Composable
internal fun WithSoftShadow(content: @Composable () -> Unit) {
    val base = androidx.compose.material3.LocalTextStyle.current
    androidx.compose.runtime.CompositionLocalProvider(androidx.compose.material3.LocalTextStyle provides base.copy(shadow = SOFT_TEXT_SHADOW), content = content)
}
