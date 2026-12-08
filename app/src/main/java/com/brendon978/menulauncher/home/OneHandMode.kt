package com.brendon978.menulauncher.home

import com.brendon978.menulauncher.ui.Motion
import androidx.compose.animation.togetherWith

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.LetterIndex
import com.brendon978.menulauncher.pet.petArea
import com.brendon978.menulauncher.pet.petObstacle
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.activeFavorites

/**
 * Metade de baixo: favoritos (ou os apps da letra escolhida) + controles de música; barra de letras à direita.
 * [resetSignal] muda quando o usuário volta para a tela inicial: a seleção volta para ★.
 */
@Composable
fun OneHandMode(
    apps: List<AppEntry>,
    settings: LauncherSettings,
    strokeColor: Int,
    renderer: IconRenderer,
    resetSignal: Int,
    /** Altura ocupada no topo (0 = não limita a lista além da metade da tela). */
    reservedTop: Dp = 0.dp,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    musicSlotBottom: @Composable () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selected by rememberSaveable { mutableStateOf(LetterIndex.STAR) }
    LaunchedEffect(resetSignal) { selected = LetterIndex.STAR }

    val groups = remember(apps) { LetterIndex.group(apps) }
    val byKey = remember(apps) { apps.associateBy { it.key } }
    // favoritos por horário: relê a cada minuto, enquanto a opção estiver ligada
    val profile by androidx.compose.runtime.produceState(com.brendon978.menulauncher.settings.currentProfile()) {
        while (true) {
            kotlinx.coroutines.delay(60_000)
            value = com.brendon978.menulauncher.settings.currentProfile()
        }
    }
    val activeFavorites = settings.activeFavorites(profile)
    val favorites = remember(activeFavorites, byKey) { activeFavorites.mapNotNull { byKey[it] } }
    // travessura do Glitch: empurra o primeiro favorito até você cutucar ele
    val pushed by androidx.compose.animation.core.animateDpAsState(
        if (com.brendon978.menulauncher.pet.GlitchMischief.current.value == com.brendon978.menulauncher.pet.Mischief.ICON) 46.dp else 0.dp,
        Motion.spring(),
        label = "empurrao",
    )
    val color = Color(strokeColor)
    val tap = rememberLightTap()

    val shown = if (selected == LetterIndex.STAR) favorites else groups[selected].orEmpty()
    val header = when {
        selected == LetterIndex.STAR -> "Favoritos"
        shown.isEmpty() -> "$selected · nenhum app"
        else -> selected.toString()
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val half = maxHeight / 2
        val listMax = if (reservedTop > 0.dp) minOf(half, (maxHeight - reservedTop).coerceAtLeast(MIN_LIST)) else half
        Column(
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .heightIn(max = listMax)
                .padding(start = 22.dp, end = 52.dp)
                // a coluna é só referência (ele senta em cima); obstáculo é o que tem dentro, justo
                .petArea("list"),
        ) {
            if (settings.showMostUsed && selected == LetterIndex.STAR) {
                val most = remember(settings.usage, activeFavorites, byKey) {
                    com.brendon978.menulauncher.settings.Usage.top(settings.usage, 5, activeFavorites.toSet()).mapNotNull { byKey[it] }
                }
                if (most.isNotEmpty()) {
                    Text("Mais usados", color = color.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp).petObstacle("mais-usados-titulo"))
                    androidx.compose.foundation.layout.Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.padding(bottom = 14.dp).petObstacle("mais-usados"),
                    ) {
                        most.forEach { entry ->
                            androidx.compose.foundation.layout.Box(
                                Modifier.launchOrigin().combinedClickableCompat(onClick = { tap(); onLaunch(entry) }, onLongClick = { onAppLongPress(entry) }),
                            ) { AppIcon(entry, settings.iconOverrides[entry.key], strokeColor, 28.dp, renderer) }
                        }
                    }
                }
            }
            Text(header, color = color.copy(alpha = 0.6f), fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp).petObstacle("lista-titulo"))
            // trocar de letra: a lista sai esmaecendo e a nova entra subindo de leve (sem salto)
            androidx.compose.animation.AnimatedContent(
                targetState = selected,
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(Motion.fade(Motion.SHORT)) +
                        androidx.compose.animation.slideInVertically(Motion.offset) { it / 10 }) togetherWith
                        androidx.compose.animation.fadeOut(Motion.fade(Motion.SHORT)) using
                        androidx.compose.animation.SizeTransform(clip = false) { _, _ -> Motion.spring() }
                },
                contentAlignment = Alignment.BottomStart,
                modifier = Modifier.weight(1f, fill = false),
                label = "letra",
            ) { letter ->
            val shown = if (letter == LetterIndex.STAR) favorites else groups[letter].orEmpty()
            LazyColumn(
                verticalArrangement = Arrangement.Bottom,
            ) {
                itemsIndexed(shown, key = { _, it -> it.key.encode() }) { i, entry ->
                    val first = letter == LetterIndex.STAR && entry === shown.first()
                    // a lista é desenhada de baixo para cima: a cascata começa pelo item de baixo, perto do polegar
                    Box(Modifier.cascadeIn(shown.size - 1 - i, resetSignal).then(if (first) Modifier.offset(x = pushed) else Modifier)) {
                        AppRow(
                            entry = entry,
                            override = settings.iconOverrides[entry.key],
                            color = strokeColor,
                            renderer = renderer,
                            onClick = { onLaunch(entry) },
                            onLongClick = { onAppLongPress(entry) },
                            tracksBadge = true,
                            onSwipe = if (settings.swipeAppActions) ({ onAppLongPress(entry) }) else null,
                            petKey = "app:${entry.key.encode()}",
                        )
                    }
                }
                if (letter == LetterIndex.STAR) item(key = "adicionar") { AddFavoritesLine(color, Modifier.padding(start = 4.dp)) }
            }
            }
            Box(Modifier.petObstacle("musica-baixo")) { musicSlotBottom() }
            Box(Modifier.height(8.dp))
        }
        AlphabetBar(
            selected = selected,
            available = groups.keys,
            color = color,
            onSelect = { selected = it },
            onSearch = onSearch,
            autoHide = settings.alphabetAutoHide,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .heightIn(max = half)
                .padding(end = 4.dp, bottom = 8.dp)
                .petObstacle("bar"),
        )
    }
}

/** Pelo menos duas linhas e o título: a lista nunca some, mesmo com o topo cheio. */
private val MIN_LIST = 110.dp

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLongClick: () -> Unit): Modifier =
    this.then(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick))
