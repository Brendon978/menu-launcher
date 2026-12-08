package com.brendon978.menulauncher.home

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.Crossfade
import com.brendon978.menulauncher.ui.LocalIconStyle
import com.brendon978.menulauncher.ui.Motion
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import com.brendon978.menulauncher.pet.Area
import com.brendon978.menulauncher.pet.LocalPetObstacles
import com.brendon978.menulauncher.pet.PetObstacles
import com.brendon978.menulauncher.pet.RobotPet
import com.brendon978.menulauncher.pet.petObstacle
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.settings.HomeMode
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.effectiveClock
import com.brendon978.menulauncher.settings.effectiveClockAlignH
import com.brendon978.menulauncher.settings.effectiveClockAlignV
import com.brendon978.menulauncher.settings.ClockAlignH
import com.brendon978.menulauncher.settings.ClockAlignV
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Alignment
import com.brendon978.menulauncher.settings.listensDoubleTap

@Composable
fun HomeScreen(
    homeOnTop: Boolean,
    apps: List<AppEntry>,
    settings: LauncherSettings,
    /** A cor efetiva do traço (ver rememberStrokeColor). */
    strokeColor: Int,
    renderer: IconRenderer,
    resetSignal: Int,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onEmptyLongPress: () -> Unit,
    /** "+ Adicionar" no fim dos favoritos abre o seletor; null não mostra a linha. */
    onAddFavorites: (() -> Unit)? = null,
    musicSlotTop: @Composable () -> Unit = {},
    musicSlotBottom: @Composable () -> Unit = {},
    onSearch: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onSwipeUp: () -> Unit = {},
    onEmptyDoubleTap: () -> Unit = {},
    onNoteChange: (String) -> Unit = {},
    /** Texto do tempo de tela; null não mostra nada. */
    screenTime: String? = null,
    musicPlaying: Boolean = false,
    /** Fim do modo foco em epoch ms (0 = sem foco): o Glitch fica de guarda com o contador. */
    focusEndsAt: Long = 0L,
    /** Desenhado por cima de tudo (símbolo flutuante da IA). */
    overlay: @Composable () -> Unit = {},
) {
    val color = Color(strokeColor)
    val obstacles = remember { PetObstacles() }
    // os gestos ficam escutando por muito tempo: sem isto rodaria a ação escolhida antes da troca nos Ajustes
    val swipeDown by rememberUpdatedState(onSwipeDown)
    val swipeUp by rememberUpdatedState(onSwipeUp)
    val doubleTap by rememberUpdatedState(onEmptyDoubleTap)
    val listensDoubleTap = settings.listensDoubleTap()
    val growsTop = settings.showNote || settings.showContacts || screenTime != null
    CompositionLocalProvider(LocalPetObstacles provides obstacles, LocalAddFavorites provides onAddFavorites) {
    Box(
        Modifier
            .fillMaxSize()
            // só observa os toques (não consome): os olhos do Glitch seguem o seu dedo
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        ev.changes.firstOrNull()?.let {
                            com.brendon978.menulauncher.pet.GlitchSignals.lastTouch = Triple(it.position.x, it.position.y, System.currentTimeMillis())
                        }
                    }
                }
            }
            .pointerInput(listensDoubleTap) {
                detectTapGestures(
                    onLongPress = { onEmptyLongPress() },
                    // só escuta toque duplo com a opção ligada (senão o toque simples nem espera)
                    onDoubleTap = if (listensDoubleTap) ({ doubleTap() }) else null,
                )
            }
            // deslizar para baixo e para cima: a ação escolhida (padrão: notificações e busca)
            .pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onDragEnd = {
                        val min = 90.dp.toPx()
                        if (dy > min) swipeDown() else if (dy < -min) swipeUp()
                    },
                ) { _, d -> dy += d }
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // trocar layout ou tema esmaece de um para o outro (o de saída fica com a cara antiga até sumir)
        val look = HomeLook(settings.mode, strokeColor, settings.iconStyle, settings.clockStyle, settings.clockFont, settings.appFont)
        Crossfade(look, animationSpec = Motion.fade(Motion.LONG), modifier = Modifier.fillMaxSize(), label = "layout") { lk ->
        val strokeColor = lk.stroke
        val color = Color(lk.stroke)
        CompositionLocalProvider(LocalIconStyle provides lk.iconStyle) {
        when (lk.mode) {
            HomeMode.ONE_HAND -> BoxWithConstraints(Modifier.fillMaxSize()) {
                val alignH = settings.effectiveClockAlignH()
                val alignV = settings.effectiveClockAlignV()
                val density = LocalDensity.current
                // altura do bloco do relógio (sem o respiro de cima), para centralizar sem invadir a lista
                var blockHeight by remember { mutableIntStateOf(0) }
                val block = with(density) { blockHeight.toDp() }
                val top = rememberClockTop(alignV, maxHeight, block, base = 24.dp, maxBottom = maxHeight - ONE_HAND_LIST_MIN)
                val moved = alignV != ClockAlignV.TOP
                Column(
                    horizontalAlignment = alignH.horizontal,
                    modifier = Modifier
                        .align(Alignment.TopStart.copyHorizontal(alignH))
                        .padding(start = 22.dp, end = 22.dp, top = top)
                        // com o que é novo ligado a coluna cresce: a lista respeita o que sobrar
                        .onSizeChanged { blockHeight = it.height }
                        .petObstacle("top"),
                ) {
                    TopInfo(color, showNextEvent = settings.showNextEvent, screenTime = screenTime, style = settings.effectiveClock(), align = alignH)
                    if (settings.showQuickActions) QuickActions(color, settings.quickActions)
                    TopExtras(settings, color, onNoteChange)
                    musicSlotTop()
                }
                OneHandMode(
                    apps = apps,
                    settings = settings,
                    strokeColor = strokeColor,
                    renderer = renderer,
                    resetSignal = resetSignal,
                    reservedTop = if (growsTop || moved) top + block else 0.dp,
                    onLaunch = onLaunch,
                    onAppLongPress = onAppLongPress,
                    musicSlotBottom = musicSlotBottom,
                    onSearch = onSearch,
                )
            }
            // Grade: player ao lado do relógio; a grade começa logo abaixo do que for mais alto.
            // Relógio no centro: o player desce para baixo dele; à direita: o player fica à esquerda.
            HomeMode.GRID -> Column(Modifier.fillMaxSize()) {
                val alignH = settings.effectiveClockAlignH()
                val info: @Composable () -> Unit = {
                    Column(horizontalAlignment = alignH.horizontal) {
                        TopInfo(color, showNextEvent = settings.showNextEvent, screenTime = screenTime, style = settings.effectiveClock(), align = alignH)
                        if (settings.showQuickActions) QuickActions(color, settings.quickActions)
                        TopExtras(settings, color, onNoteChange)
                    }
                }
                val headerPad = Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 12.dp)
                when (alignH) {
                    ClockAlignH.START -> Row(headerPad) {
                        info()
                        Box(Modifier.weight(1f).padding(start = 16.dp)) { musicSlotTop() }
                    }
                    ClockAlignH.CENTER -> Column(headerPad, horizontalAlignment = Alignment.CenterHorizontally) {
                        info()
                        musicSlotTop()
                    }
                    ClockAlignH.END -> Row(headerPad) {
                        Box(Modifier.weight(1f).padding(end = 16.dp)) { musicSlotTop() }
                        info()
                    }
                }
                GridMode(
                    apps = apps,
                    settings = settings,
                    strokeColor = strokeColor,
                    renderer = renderer,
                    onLaunch = onLaunch,
                    onAppLongPress = onAppLongPress,
                    musicSlotBottom = musicSlotBottom,
                    onSearch = onSearch,
                    modifier = Modifier.weight(1f),
                )
            }
            HomeMode.PANEL -> PanelMode(
                apps = apps, settings = settings, strokeColor = strokeColor, renderer = renderer, resetSignal = resetSignal,
                screenTime = screenTime, onLaunch = onLaunch, onAppLongPress = onAppLongPress, onSearch = onSearch,
                onNoteChange = onNoteChange, musicSlotTop = musicSlotTop, musicSlotBottom = musicSlotBottom,
            )
            HomeMode.MINIMAL -> MinimalMode(
                apps = apps, settings = settings, strokeColor = strokeColor, renderer = renderer, resetSignal = resetSignal,
                screenTime = screenTime, onLaunch = onLaunch, onAppLongPress = onAppLongPress, onSearch = onSearch,
                onNoteChange = onNoteChange, musicSlotTop = musicSlotTop, musicSlotBottom = musicSlotBottom,
            )
            HomeMode.CONSOLE -> ConsoleMode(
                apps = apps, settings = settings, strokeColor = strokeColor, renderer = renderer, resetSignal = resetSignal,
                screenTime = screenTime, onLaunch = onLaunch, onAppLongPress = onAppLongPress, onSearch = onSearch,
                onNoteChange = onNoteChange, musicSlotTop = musicSlotTop, musicSlotBottom = musicSlotBottom,
            )
        }
        }
        }
        // na grade não há espaço livre para ele andar
        if (settings.mode.hasPet && settings.showPet) PetLayer(color, musicPlaying, settings, homeOnTop, focusEndsAt)
        overlay()
    }
    }
}

/** O que muda a cara da tela inicial; trocar qualquer um faz o esmaecer entre o antes e o depois. */
private data class HomeLook(
    val mode: HomeMode,
    val stroke: Int,
    val iconStyle: com.brendon978.menulauncher.settings.IconStyle,
    val clock: com.brendon978.menulauncher.settings.ClockStyle?,
    val clockFont: com.brendon978.menulauncher.settings.LauncherFont?,
    val appFont: com.brendon978.menulauncher.settings.LauncherFont?,
)

/** Espaço mínimo da lista do modo uma mão (título e duas linhas): o relógio nunca desce até ela. */
private val ONE_HAND_LIST_MIN = 150.dp

/** Mesmo alinhamento de cima, só trocando o lado. */
private fun Alignment.copyHorizontal(h: ClockAlignH): Alignment = when (h) {
    ClockAlignH.START -> Alignment.TopStart
    ClockAlignH.CENTER -> Alignment.TopCenter
    ClockAlignH.END -> Alignment.TopEnd
}

/** Layouts com espaço livre para o Glitch andar. */
val HomeMode.hasPet: Boolean get() = this != HomeMode.GRID

/** O que entra no topo só quando ligado nos Ajustes. */
@Composable
internal fun TopExtras(settings: LauncherSettings, color: Color, onNoteChange: (String) -> Unit) {
    if (settings.showNote) QuickNote(settings.noteText, color, onNoteChange)
    if (settings.showContacts && settings.contactShortcuts.isNotEmpty()) ContactShortcutsRow(settings.contactShortcuts, color)
}

/** Camada do robozinho: a tela inteira, menos o que está marcado como obstáculo (com uma folga pequena). */
@Composable
private fun PetLayer(color: Color, musicPlaying: Boolean, settings: LauncherSettings, homeOnTop: Boolean, focusEndsAt: Long) {
    val reg = LocalPetObstacles.current ?: return
    val density = LocalDensity.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot(); size = it.size },
    ) {
        if (size == IntSize.Zero) return@Box
        val gap = with(density) { 4.dp.toPx() }
        val margin = with(density) { 12.dp.toPx() }
        val obstacles = reg.rects.values.map {
            Area(it.left - origin.x - gap, it.top - origin.y - gap, it.right - origin.x + gap, it.bottom - origin.y + gap)
        }
        RobotPet(
            color = color,
            musicPlaying = musicPlaying,
            homeOnTop = homeOnTop,
            focusEndsAt = focusEndsAt,
            comments = settings.glitchComments,
            mischief = settings.glitchMischief,
            birthday = settings.birthday,
            city = settings.weatherCity,
            buddy = runCatching { com.brendon978.menulauncher.pet.Buddy.valueOf(settings.glitchBuddy) }.getOrDefault(com.brendon978.menulauncher.pet.Buddy.NONE),
            aiPackage = settings.aiPackage,
            area = Area(margin, margin, size.width - margin, size.height - margin),
            named = reg.named().mapValues { (_, it) -> Area(it.left - origin.x, it.top - origin.y, it.right - origin.x, it.bottom - origin.y) },
            obstacles = obstacles,
            accessory = runCatching { com.brendon978.menulauncher.pet.Accessory.valueOf(settings.glitchAccessory) }.getOrDefault(com.brendon978.menulauncher.pet.Accessory.NONE),
            look = settings.glitchLook,
            traits = settings.glitchTraits,
            name = settings.glitchName,
        )
    }
}
