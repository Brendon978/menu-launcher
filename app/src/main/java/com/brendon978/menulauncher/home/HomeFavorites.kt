package com.brendon978.menulauncher.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.LetterIndex
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.Usage
import com.brendon978.menulauncher.settings.activeFavorites
import com.brendon978.menulauncher.settings.currentProfile

/** O que os layouts com lista mostram: favoritos do horário, mais usados e os apps por letra. */
class HomeLists(val favorites: List<AppEntry>, val mostUsed: List<AppEntry>, val groups: Map<Char, List<AppEntry>>)

/** A mesma regra do modo uma mão: favoritos por horário (relidos a cada minuto) e mais usados fora dos favoritos. */
@Composable
fun rememberHomeLists(apps: List<AppEntry>, settings: LauncherSettings): HomeLists {
    val profile by produceState(currentProfile()) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            value = currentProfile()
        }
    }
    val byKey = remember(apps) { apps.associateBy { it.key } }
    val groups = remember(apps) { LetterIndex.group(apps) }
    val active = settings.activeFavorites(profile)
    val favorites = remember(active, byKey) { active.mapNotNull { byKey[it] } }
    val most = remember(settings.showMostUsed, settings.usage, active, byKey) {
        if (!settings.showMostUsed) emptyList() else Usage.top(settings.usage, 5, active.toSet()).mapNotNull { byKey[it] }
    }
    return HomeLists(favorites, most, groups)
}

/** Linha de ícones dos mais usados. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MostUsedIcons(
    apps: List<AppEntry>,
    settings: LauncherSettings,
    strokeColor: Int,
    renderer: IconRenderer,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
) {
    val tap = rememberLightTap()
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = modifier) {
        apps.forEach { entry ->
            Box(Modifier.launchOrigin().combinedClickable(onClick = { tap(); onLaunch(entry) }, onLongClick = { onAppLongPress(entry) })) {
                AppIcon(entry, settings.iconOverrides[entry.key], strokeColor, size, renderer)
            }
        }
    }
}

/** Seletor discreto de letras: ★ volta aos favoritos; letra sem app fica apagada. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun LetterGrid(
    selected: Char,
    available: Set<Char>,
    color: Color,
    onSelect: (Char) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = TextStyle(fontSize = 13.sp),
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        LetterIndex.BAR.forEach { c ->
            val enabled = c == LetterIndex.STAR || c in available
            val isSel = c == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .background(if (isSel) color else Color.Transparent, RoundedCornerShape(6.dp))
                    .clickable(enabled = enabled) { onSelect(c) },
            ) {
                Text(
                    c.toString(),
                    style = textStyle,
                    color = when {
                        isSel -> Color(0xFF0C0C0E)
                        enabled -> color
                        else -> color.copy(alpha = .25f)
                    },
                )
            }
        }
    }
}

/** Ponto de partida comum: clique com toque leve e origem marcada para a animação de abrir. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Modifier.appClick(entry: AppEntry, onLaunch: (AppEntry) -> Unit, onAppLongPress: (AppEntry) -> Unit): Modifier {
    val tap = rememberLightTap()
    return this.launchOrigin().combinedClickable(onClick = { tap(); onLaunch(entry) }, onLongClick = { onAppLongPress(entry) })
}

/** Abre o seletor de favoritos (o mesmo dos Ajustes); null = a linha "+ Adicionar" não aparece. */
val LocalAddFavorites = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

/** Linha discreta no fim dos favoritos (ou sozinha, com a lista vazia): abre o seletor. */
@Composable
fun AddFavoritesLine(color: Color, modifier: Modifier = Modifier, text: String = "+ Adicionar", style: TextStyle = TextStyle(fontSize = 13.sp)) {
    val open = LocalAddFavorites.current ?: return
    Text(
        text,
        style = style,
        color = color.copy(alpha = .45f),
        modifier = modifier
            .clickable(onClickLabel = "Adicionar favoritos", onClick = open)
            .padding(vertical = 10.dp, horizontal = 2.dp),
    )
}
