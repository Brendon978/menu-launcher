package com.brendon978.menulauncher.settingsui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.BuildConfig
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.settings.Backup
import com.brendon978.menulauncher.settings.FavoritesOps
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.Preset
import com.brendon978.menulauncher.settings.TimeProfile
import com.brendon978.menulauncher.home.drawQuickAction
import com.brendon978.menulauncher.settings.activeFavorites
import com.brendon978.menulauncher.settings.applyPreset
import com.brendon978.menulauncher.settings.currentProfile
import com.brendon978.menulauncher.settings.editFavorites
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Motion
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.Type
import com.brendon978.menulauncher.ui.themed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Tema que acabou de ser aplicado, com os ajustes de antes para o "Desfazer". */
private data class AppliedPreset(val preset: Preset, val before: LauncherSettings, val token: Int)

/**
 * Toque longo numa área vazia abre aqui. A principal tem a prévia, a busca e seis cartões;
 * cada cartão abre uma tela com as opções dele. Voltar do sistema volta uma tela.
 */
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    apps: Map<AppKey, AppEntry>,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    hasUsageAccess: Boolean,
    onSetDefaultLauncher: () -> Unit,
    visitColor: Color,
    focus: com.brendon978.menulauncher.pet.FocusState,
    onStartFocus: (Int) -> Unit,
    onStopFocus: () -> Unit,
    aiSection: @Composable () -> Unit,
    onClose: () -> Unit,
    renderer: com.brendon978.menulauncher.icons.IconRenderer,
    strokeColor: Int,
    /** Tela em que os Ajustes abrem (o cartão "Visual" do menu do Glitch abre direto no Estúdio). */
    startPage: SettingsPage = SettingsPage.MAIN,
) {
    var page by rememberSaveable { mutableStateOf(startPage) }
    // opção que a busca pediu: a página rola até ela e pisca
    var target by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var applied by remember { mutableStateOf<AppliedPreset?>(null) }
    var tokens by remember { mutableIntStateOf(0) }
    val accent = visitColor
    val holder = rememberSaveableStateHolder()
    val focusManager = LocalFocusManager.current

    fun open(p: SettingsPage, id: String? = null) {
        focusManager.clearFocus()
        target = id
        page = p
    }

    BackHandler(enabled = page != SettingsPage.MAIN || query.isNotEmpty()) {
        if (page != SettingsPage.MAIN) {
            // do Estúdio volta para a seção Glitch, de onde ele se abre
            page = if (page == SettingsPage.STUDIO) SettingsPage.GLITCH else SettingsPage.MAIN
            target = null
            applied = null
        } else {
            query = ""
            focusManager.clearFocus()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Surfaces.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                // entrar numa tela desliza da direita; voltar para a principal, da esquerda
                val back = targetState == SettingsPage.MAIN || (initialState == SettingsPage.STUDIO && targetState == SettingsPage.GLITCH)
                val dir = if (back) -1 else 1
                (slideInHorizontally(Motion.offset) { dir * it / 5 } + fadeIn(Motion.fade())) togetherWith
                    (slideOutHorizontally(Motion.offset) { -dir * it / 8 } + fadeOut(Motion.fade(Motion.SHORT)))
            },
            label = "ajustes",
        ) { p ->
            holder.SaveableStateProvider(p.name) {
                val back = { page = SettingsPage.MAIN; target = null; applied = null }
                when (p) {
                    SettingsPage.MAIN -> MainPage(settings, accent, query, { query = it }, onClose, ::open)
                    SettingsPage.STYLE -> StylePage(settings, accent, target, back, onChange) { preset ->
                        val before = settings
                        onChange { applyPreset(it, preset) }
                        applied = AppliedPreset(preset, before, ++tokens)
                    }
                    SettingsPage.HOME -> SubPage(p, target, back) { HomePage(settings, apps, accent, hasUsageAccess, renderer, strokeColor, onChange) }
                    SettingsPage.GLITCH -> SubPage(p, target, back) {
                        GlitchPage(settings, apps, visitColor, accent, focus, onChange, onStartFocus, onStopFocus) { open(SettingsPage.STUDIO) }
                    }
                    SettingsPage.STUDIO -> GlitchStudio(
                        settings, visitColor, accent, focus.completed, target,
                        onBack = { page = SettingsPage.GLITCH; target = null },
                        onChange = onChange,
                    )
                    SettingsPage.WALLPAPER -> SubPage(p, target, back) { WallpaperPage(settings, onChange) }
                    SettingsPage.GESTURES -> SubPage(p, target, back) { GesturesPage(settings, apps, accent, onChange, aiSection) }
                    SettingsPage.SYSTEM -> SubPage(p, target, back) { SystemPage(settings, onChange, onSetDefaultLauncher) }
                }
            }
        }

        // "Tema X aplicado · Desfazer" por ~4 s
        val shown = applied
        LaunchedEffect(shown?.token) {
            if (shown != null) {
                delay(4_000)
                if (applied?.token == shown.token) applied = null
            }
        }
        AnimatedVisibility(
            visible = shown != null,
            enter = fadeIn(Motion.fade()) + slideInVertically(Motion.offset) { it / 2 },
            exit = fadeOut(Motion.fade(Motion.SHORT)) + slideOutVertically(Motion.offset) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            var last by remember { mutableStateOf(shown) }
            if (shown != null) last = shown
            last?.let { a ->
                PresetSnackbar(a.preset.label, accent) {
                    onChange { undoPreset(it, a.before) }
                    applied = null
                }
            }
        }
    }
}

@Composable
private fun PresetSnackbar(name: String, accent: Color, onUndo: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(Space.l)
            .fillMaxWidth()
            .background(Surfaces.border, Shapes.m)
            .padding(start = Space.l, end = Space.xs),
    ) {
        Text("Tema $name aplicado", style = Type.body.themed(), color = Ink.primary, modifier = Modifier.weight(1f).padding(vertical = Space.m))
        Text(
            "Desfazer",
            style = Type.body.themed().copy(fontWeight = FontWeight.SemiBold),
            color = accent,
            modifier = Modifier.clickable(onClick = onUndo).padding(horizontal = Space.m, vertical = Space.m),
        )
    }
}

// ---- tela principal ----

@Composable
private fun MainPage(
    settings: LauncherSettings,
    accent: Color,
    query: String,
    onQuery: (String) -> Unit,
    onClose: () -> Unit,
    onOpen: (SettingsPage, String?) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Space.l)
            .padding(bottom = Space.xl),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = Space.m)) {
            Column(Modifier.weight(1f)) {
                Text("Ajustes", color = Ink.primary, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                Text("${settings.glitchName} · versão ${BuildConfig.VERSION_NAME}", style = Type.caption.themed(), color = Ink.secondary)
            }
            IconButtonBox(onClick = onClose, label = "Fechar") { CloseMark() }
        }
        Spacer(Modifier.height(Space.m))
        HomeLivePreview(settings, accent)
        Spacer(Modifier.height(Space.m))
        SearchField(query, onQuery)
        Spacer(Modifier.height(Space.m))
        if (query.isBlank()) {
            CategoryGrid(settings) { onOpen(it, null) }
        } else {
            SearchResults(query) { item -> onQuery(""); onOpen(item.page, item.id) }
        }
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(Surfaces.card, Shapes.m)
            .border(1.dp, Surfaces.border, Shapes.m)
            .padding(horizontal = Space.m),
    ) {
        Canvas(Modifier.size(16.dp)) { Pic.SEARCH.draw(this, Ink.secondary) }
        Spacer(Modifier.width(Space.s + 2.dp))
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Buscar nos ajustes", style = Type.body.themed(), color = Ink.secondary)
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = Type.body.themed().copy(color = Ink.primary),
                cursorBrush = SolidColor(Ink.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(36.dp).clickable { onQuery("") }) { CloseMark(12.dp) }
        }
    }
}

@Composable
private fun SearchResults(query: String, onPick: (SettingItem) -> Unit) {
    val results = remember(query) { searchSettings(query) }
    if (results.isEmpty()) {
        Text("Nada encontrado para “${query.trim()}”.", style = Type.body.themed(), color = Ink.secondary, modifier = Modifier.padding(Space.s))
        return
    }
    SettingsGroup("Resultados") {
        results.forEachIndexed { i, item ->
            if (i > 0) RowDivider()
            SettingRow(item.page.pic, item.page.tint, item.title, "${item.page.title} · ${item.hint}", onClick = { onPick(item) }) { Chevron() }
        }
    }
}

private val CATEGORIES = listOf(
    SettingsPage.STYLE, SettingsPage.HOME, SettingsPage.GLITCH, SettingsPage.WALLPAPER, SettingsPage.GESTURES, SettingsPage.SYSTEM,
)

@Composable
private fun CategoryGrid(settings: LauncherSettings, onOpen: (SettingsPage) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CATEGORIES.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { p ->
                    Column(
                        Modifier
                            .weight(1f)
                            .heightIn(min = 112.dp)
                            .background(Surfaces.card, Shapes.l)
                            .border(1.dp, Surfaces.border, Shapes.l)
                            .clickable { onOpen(p) }
                            .padding(Space.m),
                    ) {
                        PicBlock(p.pic, p.tint, 36.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(p.title, style = Type.body.themed().copy(fontWeight = FontWeight.SemiBold), color = Ink.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            pageSummary(p, settings, BuildConfig.VERSION_NAME),
                            style = Type.caption.themed(), color = Ink.secondary, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// ---- moldura das outras telas ----

/** Cabeçalho das telas de dentro: voltar e o título. */
@Composable
internal fun PageHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = Space.m, bottom = Space.s)) {
        IconButtonBox(onClick = onBack, label = "Voltar") {
            Canvas(Modifier.size(14.dp)) {
                val w = size.width
                drawLine(Ink.primary, Offset(w * .64f, w * .16f), Offset(w * .3f, w * .5f), w * .13f, StrokeCap.Round)
                drawLine(Ink.primary, Offset(w * .3f, w * .5f), Offset(w * .64f, w * .84f), w * .13f, StrokeCap.Round)
            }
        }
        Spacer(Modifier.width(Space.m))
        Text(title, color = Ink.primary, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun IconButtonBox(onClick: () -> Unit, label: String, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(40.dp)
            .background(Surfaces.card, Shapes.s)
            .border(1.dp, Surfaces.border, Shapes.s)
            .clickable(onClickLabel = label, onClick = onClick),
    ) { content() }
}

@Composable
private fun CloseMark(size: androidx.compose.ui.unit.Dp = 14.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawLine(Ink.primary, Offset(w * .18f, w * .18f), Offset(w * .82f, w * .82f), w * .13f, StrokeCap.Round)
        drawLine(Ink.primary, Offset(w * .82f, w * .18f), Offset(w * .18f, w * .82f), w * .13f, StrokeCap.Round)
    }
}

@Composable
private fun SubPage(page: SettingsPage, target: String?, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val scroll = rememberScrollState()
    AnchoredColumn(
        scroll, target,
        Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = Space.l).padding(bottom = Space.xl),
    ) {
        PageHeader(page.title, onBack)
        content()
    }
}

// ---- Tela inicial ----

@Composable
private fun HomePage(
    settings: LauncherSettings,
    apps: Map<AppKey, AppEntry>,
    accent: Color,
    hasUsageAccess: Boolean,
    renderer: com.brendon978.menulauncher.icons.IconRenderer,
    strokeColor: Int,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    val tint = SettingsPage.HOME.tint
    SettingsGroup("Na tela") {
        SwitchItem("mostUsed", Pic.STAR, tint, accent, settings.showMostUsed) { v -> onChange { it.copy(showMostUsed = v) } }
        RowDivider()
        SwitchItem("quickActions", Pic.BOLT, tint, accent, settings.showQuickActions) { v -> onChange { it.copy(showQuickActions = v) } }
        if (settings.showQuickActions) QuickActionsEditor(settings, accent, onChange)
        RowDivider()
        NextEventToggle(settings.showNextEvent, accent) { v -> onChange { it.copy(showNextEvent = v) } }
        RowDivider()
        ScreenTimeToggle(settings.showScreenTime, hasUsageAccess, accent) { v -> onChange { it.copy(showScreenTime = v) } }
        RowDivider()
        SwitchItem("note", Pic.NOTE, tint, accent, settings.showNote) { v -> onChange { it.copy(showNote = v) } }
        RowDivider()
        SwitchItem("music", Pic.MUSIC, tint, accent, settings.showMusic) { v -> onChange { it.copy(showMusic = v) } }
    }
    SettingsGroup("Contatos") {
        ContactsSection(settings, accent, onChange)
        RowDivider()
        ContactsToggle(settings.searchContacts, accent) { v -> onChange { it.copy(searchContacts = v) } }
    }
    SettingsGroup("Favoritos") {
        SwitchItem(
            "timeProfiles", Pic.CLOCK, tint, accent, settings.timeProfiles,
            hint = "Listas diferentes de dia, no trabalho (seg. a sex., 8h às 18h) e à noite (19h às 7h).",
        ) { v -> onChange { it.copy(timeProfiles = v) } }
        RowDivider()
        FavoritesBlock(settings, apps, renderer, strokeColor, onChange)
    }
    SettingsGroup("Apps escondidos") {
        if (settings.hiddenApps.isEmpty()) {
            SettingRow(Pic.EYE_OFF, tint, SettingsCatalog["hiddenApps"].title, "Nenhum. Segure um app na tela inicial para esconder.", id = "hiddenApps")
        } else {
            GroupBlock(id = "hiddenApps") {
                Text("A busca ainda acha os escondidos.", style = Type.caption.themed(), color = Ink.secondary)
            }
            settings.hiddenApps.forEach { key ->
                RowDivider()
                SettingRow(Pic.EYE_OFF, tint, apps[key]?.label ?: key.packageName, null) {
                    Text(
                        "Mostrar",
                        style = Type.body.themed(),
                        color = accent,
                        modifier = Modifier.clickable { onChange { it.copy(hiddenApps = it.hiddenApps - key) } }.padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritesBlock(
    settings: LauncherSettings,
    apps: Map<AppKey, AppEntry>,
    renderer: com.brendon978.menulauncher.icons.IconRenderer,
    strokeColor: Int,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    var editing by rememberSaveable { mutableStateOf(currentProfile()) }
    var picking by remember { mutableStateOf(false) }
    val tint = SettingsPage.HOME.tint
    val shown = settings.activeFavorites(editing)
    GroupBlock(id = "favorites") {
        BlockLabel(Pic.STAR, tint, SettingsCatalog["favorites"].title)
        if (settings.timeProfiles) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeProfile.entries.forEach { p -> Chip(p.label, editing == p) { editing = p } }
            }
        }
        Text(
            if (shown.isEmpty()) "Nenhum ainda. Toque em Adicionar apps."
            else "Segure e arraste uma linha para mudar a ordem.",
            style = Type.caption.themed(), color = Ink.secondary,
        )
    }
    ReorderableColumn(shown, 56.dp, onReorder = { l -> onChange { s -> s.editFavorites(editing) { l } } }) { key, dragging ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxSize()
                .background(if (dragging) Surfaces.raised else Color.Transparent)
                .padding(start = Space.m),
        ) {
            val entry = apps[key]
            if (entry != null) com.brendon978.menulauncher.home.AppIcon(entry, settings.iconOverrides[key], strokeColor, 22.dp, renderer, tracksBadge = false)
            Spacer(Modifier.width(Space.m))
            Text(entry?.label ?: key.packageName, style = Type.body.themed(), color = Ink.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            DragHandle()
            SmallButton("✕", enabled = true) { onChange { s -> s.editFavorites(editing) { FavoritesOps.toggle(it, key) } } }
        }
    }
    RowDivider()
    SettingRow(Pic.STAR, tint, "Adicionar apps", "Marque vários de uma vez.", onClick = { picking = true }) { Chevron() }
    if (settings.timeProfiles) {
        GroupBlock {
            Text("A lista escolhida acima é a que o seletor e o arrastar mudam.", style = Type.caption.themed(), color = Ink.secondary)
        }
    }
    if (picking) {
        FavoritesPickerSheet(apps.values, settings, editing, renderer, strokeColor, onApply = { picked ->
            picking = false
            onChange { it.withPickedFavorites(editing, picked) }
        }, onDismiss = { picking = false })
    }
}

/** Alça de arrastar: duas linhas curtas. */
@Composable
internal fun DragHandle() {
    Canvas(Modifier.padding(horizontal = Space.s).size(16.dp)) {
        val w = size.width
        drawLine(Ink.secondary, Offset(w * .15f, w * .38f), Offset(w * .85f, w * .38f), w * .1f, StrokeCap.Round)
        drawLine(Ink.secondary, Offset(w * .15f, w * .62f), Offset(w * .85f, w * .62f), w * .1f, StrokeCap.Round)
    }
}

/** Fileira dos atalhos rápidos: a de agora (arrastar para ordenar, ✕ para tirar) e os disponíveis (toque para pôr). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun QuickActionsEditor(settings: LauncherSettings, accent: Color, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val tint = SettingsPage.HOME.tint
    val current = settings.quickActions
    val full = current.size >= com.brendon978.menulauncher.settings.QuickActionsOps.MAX
    GroupBlock {
        Text(
            if (current.isEmpty()) "Nenhum atalho. Toque num disponível para pôr." else "Na tela, nesta ordem. Segure e arraste para mudar.",
            style = Type.caption.themed(), color = Ink.secondary,
        )
    }
    ReorderableColumn(current, 52.dp, onReorder = { l -> onChange { it.copy(quickActions = l) } }) { a, dragging ->
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize().background(if (dragging) Surfaces.raised else Color.Transparent).padding(start = Space.m),
        ) {
            QuickIcon(a, tint)
            Spacer(Modifier.width(Space.m))
            Text(a.label, style = Type.body.themed(), color = Ink.primary, modifier = Modifier.weight(1f))
            DragHandle()
            SmallButton("✕", enabled = true) { onChange { it.copy(quickActions = com.brendon978.menulauncher.settings.QuickActionsOps.remove(it.quickActions, a)) } }
        }
    }
    val rest = com.brendon978.menulauncher.settings.QuickAction.entries.filter { it !in current }
    if (rest.isNotEmpty()) GroupBlock {
        Text(
            if (full) "Disponíveis · máximo de 6 na tela (tire um para pôr outro)" else "Disponíveis · até 6 na tela",
            style = Type.caption.themed(), color = Ink.secondary,
        )
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rest.forEach { a ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(84.dp)
                        .background(Surfaces.raised, Shapes.m)
                        .border(1.dp, Surfaces.border, Shapes.m)
                        .clickable(enabled = !full) { onChange { it.copy(quickActions = com.brendon978.menulauncher.settings.QuickActionsOps.add(it.quickActions, a)) } }
                        .padding(vertical = Space.s),
                ) {
                    QuickIcon(a, if (full) Ink.secondary else tint)
                    Text(a.label, style = Type.caption.themed(), color = Ink.primary.copy(alpha = if (full) .4f else 1f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp))
                }
            }
        }
        if (com.brendon978.menulauncher.settings.QuickAction.LOCK !in current) {
            Text("Bloquear tela: ${com.brendon978.menulauncher.system.LOCK_WARNING}", style = Type.caption.themed(), color = Ink.secondary)
        }
    }
}

@Composable
private fun QuickIcon(a: com.brendon978.menulauncher.settings.QuickAction, tint: Color) {
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(32.dp).background(tint.copy(alpha = .14f), Shapes.s)) {
        Canvas(Modifier.size(16.dp)) { drawQuickAction(a, tint) }
    }
}

// ---- Papel de parede ----

@Composable
private fun WallpaperPage(settings: LauncherSettings, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    SettingsGroup("Escolher") { WallpaperSection() }
    SettingsGroup("Troca automática") { WallpaperRotationSection(settings, onChange) }
}

// ---- Sistema ----

@Composable
private fun SystemPage(settings: LauncherSettings, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit, onSetDefaultLauncher: () -> Unit) {
    val tint = SettingsPage.SYSTEM.tint
    SettingsGroup("Tela inicial") {
        NavItem("defaultHome", Pic.CHECK, tint, onClick = onSetDefaultLauncher)
    }
    SettingsGroup("Backup") { BackupRows(settings, onChange) }
    SettingsGroup("Atualização") { UpdateRow() }
}

/** Procura versão nova no GitHub; instalar sempre passa pela confirmação do Android. */
@Composable
private fun UpdateRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Versão ${BuildConfig.VERSION_NAME}") }
    var busy by remember { mutableStateOf(false) }
    NavItem("update", Pic.REFRESH, SettingsPage.SYSTEM.tint, hint = status, enabled = !busy) {
        busy = true
        scope.launch {
            val r = com.brendon978.menulauncher.update.Updater.latest()
            when {
                r == null -> status = "Não consegui ver agora"
                !com.brendon978.menulauncher.update.isNewer(r, BuildConfig.VERSION_CODE) -> status = "Já está na versão mais nova"
                !context.packageManager.canRequestPackageInstalls() -> {
                    status = "Libere instalar apps do menu-launcher e toque de novo"
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, android.net.Uri.parse("package:" + context.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                else -> {
                    status = "Baixando…"
                    runCatching { com.brendon978.menulauncher.update.Updater.install(context, com.brendon978.menulauncher.update.Updater.download(context, r)) }
                        .onSuccess { status = r.notes.ifBlank { "Pronto para instalar" } }
                        .onFailure { status = "O download falhou" }
                }
            }
            busy = false
        }
    }
}

/** Exportar e importar ajustes (e a memória do Glitch) num arquivo de texto. */
@Composable
private fun BackupRows(settings: LauncherSettings, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { com.brendon978.menulauncher.pet.GlitchStore(context.applicationContext) }
    fun toast(m: String) = android.widget.Toast.makeText(context, m, android.widget.Toast.LENGTH_SHORT).show()
    val export = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = Backup.encode(settings, com.brendon978.menulauncher.pet.GlitchBackup.toExtras(store.load()))
            runCatching { context.contentResolver.openOutputStream(uri)!!.use { it.write(text.toByteArray()) } }
                .onSuccess { toast("Backup salvo") }.onFailure { toast("Não consegui salvar") }
        }
    }
    val import = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = runCatching { context.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }.getOrNull()
            val restored = text?.let { Backup.decode(it) }
            if (restored == null) { toast("Esse arquivo não é um backup do launcher"); return@launch }
            com.brendon978.menulauncher.pet.GlitchBackup.fromExtras(Backup.extras(text, "glitch."))?.let { mem ->
                com.brendon978.menulauncher.pet.GlitchLive.importing = true
                store.save(mem)
            }
            // não traz a primeira abertura de volta
            onChange { restored.copy(firstRunDone = true) }
            toast("Backup restaurado")
            (context as? android.app.Activity)?.recreate()
        }
    }
    val tint = SettingsPage.SYSTEM.tint
    NavItem("backupExport", Pic.UPLOAD, tint) { export.launch("menu-launcher-backup.txt") }
    RowDivider()
    NavItem("backupImport", Pic.DOWNLOAD, tint) { import.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) }
    RowDivider()
    GroupBlock {
        Text(
            "Favoritos, layout, relógio, cores, nomes, apps escondidos, gestos, nota, IA, acessório, foco e a memória do Glitch (vínculo e vontades).",
            style = Type.caption.themed(), color = Ink.secondary,
        )
    }
}

// ---- peças usadas pelas telas ----

@Composable
internal fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text,
        style = Type.body.themed().copy(fontSize = 14.sp),
        color = if (selected) Ink.onAccent else Ink.primary,
        modifier = Modifier
            .background(if (selected) Ink.primary else Surfaces.raised, Shapes.s)
            .border(1.dp, if (selected) Ink.primary else Surfaces.border, Shapes.s)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

@Composable
internal fun SmallButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(44.dp).clickable(enabled = enabled, onClick = onClick),
    ) {
        Text(text, color = Color.White.copy(alpha = if (enabled) 0.9f else 0.25f))
    }
    Spacer(Modifier.width(2.dp))
}

/** Ligar sem o acesso leva à tela do sistema; enquanto ele não for liberado, a tela inicial não mostra nada. */
@Composable
private fun ScreenTimeToggle(value: Boolean, hasAccess: Boolean, accent: Color, onToggle: (Boolean) -> Unit) {
    val context = LocalContext.current
    val hint = if (value && !hasAccess) "Falta liberar o menu-launcher em Acesso a uso de apps." else null
    SwitchItem("screenTime", Pic.TIMER, SettingsPage.HOME.tint, accent, value, hint = hint) { v ->
        onToggle(v)
        if (v && !hasAccess) runCatching {
            context.startActivity(android.content.Intent(android.provider.Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** Contatos na busca: ligar pede acesso aos contatos na hora. */
@Composable
private fun ContactsToggle(value: Boolean, accent: Color, onToggle: (Boolean) -> Unit) {
    val context = LocalContext.current
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        onToggle(granted)
    }
    SwitchItem("searchContacts", Pic.SEARCH, SettingsPage.HOME.tint, accent, value) { v ->
        if (!v) onToggle(false)
        else if (context.checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED) onToggle(true)
        else ask.launch(android.Manifest.permission.READ_CONTACTS)
    }
}

/** Ligar o próximo compromisso pede acesso à agenda na hora. */
@Composable
private fun NextEventToggle(value: Boolean, accent: Color, onToggle: (Boolean) -> Unit) {
    val context = LocalContext.current
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted ->
        onToggle(granted)
        if (!granted) android.widget.Toast.makeText(context, "Sem acesso à agenda não dá pra mostrar o compromisso", android.widget.Toast.LENGTH_SHORT).show()
    }
    SwitchItem("nextEvent", Pic.CALENDAR, SettingsPage.HOME.tint, accent, value) { v ->
        if (!v) onToggle(false)
        else if (context.checkSelfPermission(android.Manifest.permission.READ_CALENDAR) == android.content.pm.PackageManager.PERMISSION_GRANTED) onToggle(true)
        else ask.launch(android.Manifest.permission.READ_CALENDAR)
    }
}
