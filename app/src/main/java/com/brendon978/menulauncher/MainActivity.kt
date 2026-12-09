package com.brendon978.menulauncher

import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.Bundle
import android.os.Process
import android.os.UserManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.layout.Box
import com.brendon978.menulauncher.settings.effectiveClockFont
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.brendon978.menulauncher.ai.AiChooser
import com.brendon978.menulauncher.ai.AiRepository
import com.brendon978.menulauncher.ai.AiSymbol
import com.brendon978.menulauncher.ai.HoldAction
import com.brendon978.menulauncher.ai.VoiceCapture
import com.brendon978.menulauncher.ai.clampFraction
import com.brendon978.menulauncher.ai.holdAction
import com.brendon978.menulauncher.ai.pruneAi
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.apps.AppRepository
import com.brendon978.menulauncher.home.HomeScreen
import com.brendon978.menulauncher.home.SCREEN_TIME_MIN_GAP
import com.brendon978.menulauncher.home.SearchScreen
import com.brendon978.menulauncher.home.hasUsageAccess
import com.brendon978.menulauncher.home.formatScreenTime
import com.brendon978.menulauncher.home.queryScreenMillis
import com.brendon978.menulauncher.home.screenTimeLimitToComment
import com.brendon978.menulauncher.home.screenTimeLine
import com.brendon978.menulauncher.home.hasPet
import com.brendon978.menulauncher.pet.FocusEvent
import com.brendon978.menulauncher.pet.FocusState
import com.brendon978.menulauncher.pet.GlitchFocus
import com.brendon978.menulauncher.pet.GlitchFocusLive
import com.brendon978.menulauncher.pet.GlitchFocusStore
import com.brendon978.menulauncher.home.shouldRefreshScreenTime
import com.brendon978.menulauncher.icons.AppFilter
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.menu.AppActionsSheet
import com.brendon978.menulauncher.menu.RenameDialog
import com.brendon978.menulauncher.apps.organize
import com.brendon978.menulauncher.apps.withLabel
import com.brendon978.menulauncher.menu.IconPickerScreen
import com.brendon978.menulauncher.music.MusicCard
import com.brendon978.menulauncher.music.MusicControls
import com.brendon978.menulauncher.music.MusicRepository
import com.brendon978.menulauncher.onboarding.FirstRunScreen
import com.brendon978.menulauncher.settings.FavoritesOps
import com.brendon978.menulauncher.settings.GestureAction
import com.brendon978.menulauncher.settings.GestureChoice
import com.brendon978.menulauncher.settings.activeFavorites
import com.brendon978.menulauncher.settings.currentProfile
import com.brendon978.menulauncher.settings.doubleTapChoice
import com.brendon978.menulauncher.settings.editFavorites
import com.brendon978.menulauncher.settings.HomeMode
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.SettingsRepository
import com.brendon978.menulauncher.settings.usesTorchGesture
import com.brendon978.menulauncher.settingsui.SettingsScreen
import com.brendon978.menulauncher.settingsui.withPickedFavorites
import com.brendon978.menulauncher.wallpaper.WallpaperApplier
import com.brendon978.menulauncher.wallpaper.rotationDue
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tema escuro neutro para as telas internas (ajustes, seletor): branco sobre quase preto. */
private val LAUNCHER_COLORS = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    surface = Color(0xFF0C0C0E),
    onSurface = Color.White,
    onSurfaceVariant = Color.White.copy(alpha = 0.6f),
    outline = Color.White.copy(alpha = 0.3f),
)

private sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data object Search : Screen
    data class IconPicker(val entry: AppEntry) : Screen
}

class MainActivity : ComponentActivity() {
    private lateinit var appRepo: AppRepository
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var renderer: IconRenderer
    private lateinit var musicRepo: MusicRepository
    private lateinit var aiRepo: AiRepository
    private lateinit var voice: VoiceCapture
    private val listening = mutableStateOf(false)
    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        toast(if (granted) "Microfone liberado. Segure o símbolo e fale." else "Sem o microfone, segurar só abre a IA.")
    }
    private val resetSignal = mutableIntStateOf(0)
    private val screen = mutableStateOf<Screen>(Screen.Home)
    /** Tela dos Ajustes pedida de fora (o cartão "Visual" do menu do Glitch abre o Estúdio). */
    private val settingsStart = mutableStateOf(com.brendon978.menulauncher.settingsui.SettingsPage.MAIN)
    private val sheetFor = mutableStateOf<AppEntry?>(null)
    private val addingFavorites = mutableStateOf(false)
    private val renaming = mutableStateOf<AppEntry?>(null)
    private val foldering = mutableStateOf<AppEntry?>(null)
    private val isDefaultHome = mutableStateOf(false)
    private val hasMusicAccess = mutableStateOf(false)
    private val hasUsageStats = mutableStateOf(false)
    private val screenTime = mutableStateOf<String?>(null)
    private var screenTimeQueried = 0L
    private lateinit var focusStore: GlitchFocusStore
    private val focus = mutableStateOf(FocusState())
    /** Apps barrados neste foco: no primeiro ele ensina a segurar para abrir mesmo assim. */
    private var focusBlocks = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appRepo = AppRepository(this)
        settingsRepo = SettingsRepository(this)
        musicRepo = MusicRepository(this)
        aiRepo = AiRepository(this)
        voice = VoiceCapture(this)
        focusStore = GlitchFocusStore(applicationContext)
        if (BuildConfig.DEBUG) petDebug = com.brendon978.menulauncher.pet.PetDebug.register(this)
        renderer = IconRenderer(
            this,
            filterLoader = { assets.open("lawnicons/appfilter.xml").use { AppFilter.parse(it) } },
        ) { key -> appRepo.activityInfo(key)?.getIcon(0) }

        // Launcher: voltar só fecha telas internas; nunca sai da tela inicial.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                screen.value = Screen.Home
            }
        })

        lifecycleScope.launch { settingsRepo.settings.collect { settingsSnapshot = it } }
        lifecycleScope.launch { com.brendon978.menulauncher.pet.GlitchTalk.requests.collect { talkThroughGlitch() } }
        lifecycleScope.launch { GlitchFocusLive.requests.collect { focusShortcut() } }
        lifecycleScope.launch {
            com.brendon978.menulauncher.pet.GlitchSignals.openStudio.collect {
                settingsStart.value = com.brendon978.menulauncher.settingsui.SettingsPage.STUDIO
                screen.value = Screen.Settings
            }
        }
        watchScreenTime()
        watchFocus()
        setContent { LauncherTheme { Content() } }
    }

    /** Tema do launcher: fonte do app em toda a tipografia, fonte do relógio e estilo dos ícones. */
    @androidx.compose.runtime.Composable
    private fun LauncherTheme(content: @androidx.compose.runtime.Composable () -> Unit) {
        val s by settingsRepo.settings.collectAsState(initial = null)
        val appFont = s?.appFont
        val typography = remember(appFont) { com.brendon978.menulauncher.ui.launcherTypography(appFont) }
        MaterialTheme(colorScheme = LAUNCHER_COLORS, typography = typography) {
            androidx.compose.runtime.CompositionLocalProvider(
                com.brendon978.menulauncher.ui.LocalClockFont provides s?.effectiveClockFont(),
                com.brendon978.menulauncher.ui.LocalIconStyle provides (s?.iconStyle ?: com.brendon978.menulauncher.settings.IconStyle.OUTLINE),
                content = content,
            )
        }
    }

    @androidx.compose.runtime.Composable
    private fun Content() {
        run {
            val apps by appRepo.apps.collectAsState()
            val loaded by settingsRepo.settings.collectAsState(initial = null)
            val settings = loaded ?: LauncherSettings(firstRunDone = true)
            val music by musicRepo.state.collectAsState()
            // nomes próprios e apps escondidos (a busca ainda acha os escondidos)
            val visibleApps = remember(apps, settings.customLabels, settings.hiddenApps) { organize(apps, settings.customLabels, settings.hiddenApps) }
            val labeledApps = remember(apps, settings.customLabels) { apps.map { withLabel(it, settings.customLabels) } }
            val byKey = remember(labeledApps) { labeledApps.associateBy { it.key } }
            val stroke = com.brendon978.menulauncher.home.rememberStrokeColor(settings)
            val color = Color(stroke)
            val current = music.takeIf { settings.showMusic }

            // App desinstalado sai dos favoritos e das trocas de ícone.
            LaunchedEffect(apps) {
                if (apps.isNotEmpty()) {
                    val installed = apps.map { it.key }.toSet()
                    settingsRepo.update { FavoritesOps.prune(it, installed) }
                    if (settings.aiPackage?.let { !aiRepo.isInstalled(it) } == true) {
                        settingsRepo.update { pruneAi(it, emptySet()) }
                    }
                }
            }

            // voltou para a tela inicial por dentro do app (fechou os Ajustes, botão home)
            LaunchedEffect(screen.value) { rotateWallpaperIfDue() }

            val torch = if (settings.usesTorchGesture()) com.brendon978.menulauncher.home.rememberTorch() else null

            if (loaded == null) return@run // evita piscar a primeira abertura antes de ler os ajustes

            if (!settings.firstRunDone) {
                FirstRunScreen(
                    isDefaultHome = isDefaultHome.value,
                    hasMusicAccess = hasMusicAccess.value,
                    onRequestHome = ::requestHomeRole,
                    onRequestMusic = {
                        startActivity(Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    },
                    hasAi = settings.aiPackage != null,
                    aiChooser = {
                        val candidates = remember { aiRepo.discover() }
                        AiChooser(candidates, apps, settings.aiPackage) { pkg, act ->
                            updateSettings { it.copy(aiPackage = pkg, aiActivity = act) }
                        }
                    },
                    onDone = {
                        val defaults = settingsRepo.defaultFavorites(apps)
                        updateSettings { st ->
                            st.copy(firstRunDone = true, favorites = st.favorites.ifEmpty { defaults })
                        }
                    },
                )
                return@run
            }

            // A tela inicial fica sempre por baixo: o Glitch continua vivo (e o painel dele, ao vivo)
            // enquanto a busca ou os Ajustes estão abertos por cima.
            Box(Modifier.fillMaxSize()) {
            HomeScreen(
                    homeOnTop = screen.value == Screen.Home,
                    apps = visibleApps,
                    settings = settings,
                    strokeColor = stroke,
                    renderer = renderer,
                    resetSignal = resetSignal.intValue,
                    onLaunch = { openApp(it.key) },
                    onAppLongPress = ::appLongPress,
                    onEmptyLongPress = {
                        settingsStart.value = com.brendon978.menulauncher.settingsui.SettingsPage.MAIN
                        screen.value = Screen.Settings
                    },
                    onAddFavorites = { addingFavorites.value = true },
                    onSearch = { screen.value = Screen.Search },
                    onSwipeDown = { runGesture(settings.gestureDown, torch) },
                    onSwipeUp = { runGesture(settings.gestureUp, torch) },
                    onEmptyDoubleTap = { runGesture(settings.doubleTapChoice(), torch) },
                    screenTime = screenTime.value,
                    onNoteChange = { text -> updateSettings { it.copy(noteText = text) } },
                    musicPlaying = music?.playing == true,
                    focusEndsAt = focus.value.endsAt,
                    // Na grade o símbolo fica no meio dos ícones e parece parte do fundo: só no modo uma mão.
                    overlay = { if (settings.mode == HomeMode.ONE_HAND) AiOverlay(settings, apps, stroke) },
                    // Pedido do Brendon: controles logo abaixo do cartão, no topo (modo uma mão).
                    musicSlotTop = {
                        current?.let {
                            Column {
                                MusicCard(it, color)
                                MusicControls(it.playing, color, musicRepo::previous, musicRepo::playPause, musicRepo::next)
                            }
                        }
                    },
                )
            // busca, Ajustes e ícones entram subindo de leve com esmaecer; saem só esmaecendo
            androidx.compose.animation.AnimatedContent(
                targetState = screen.value,
                transitionSpec = {
                    (androidx.compose.animation.fadeIn(com.brendon978.menulauncher.ui.Motion.fade()) +
                        androidx.compose.animation.slideInVertically(com.brendon978.menulauncher.ui.Motion.offset) { it / 14 }) togetherWith
                        androidx.compose.animation.fadeOut(com.brendon978.menulauncher.ui.Motion.fade(com.brendon978.menulauncher.ui.Motion.SHORT))
                },
                contentKey = { it::class },
                label = "tela",
            ) { target ->
            if (target != Screen.Home) Box(
                Modifier
                    .fillMaxSize()
                    // toque na tela de cima não vaza para a tela inicial
                    .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
            ) {
            when (val s = target) {
                Screen.Home -> Unit
                Screen.Search -> SearchScreen(
                    apps = labeledApps,
                    settings = settings,
                    strokeColor = stroke,
                    renderer = renderer,
                    onLaunch = {
                        // barrado: volta para a tela inicial antes, para o Glitch falar lá
                        screen.value = Screen.Home
                        openApp(it.key)
                    },
                    onAppLongPress = ::appLongPress,
                )
                Screen.Settings -> SettingsScreen(
                    settings = settings,
                    apps = byKey,
                    onChange = ::updateSettings,
                    hasUsageAccess = hasUsageStats.value,
                    onSetDefaultLauncher = ::requestHomeRole,
                    visitColor = Color(stroke),
                    focus = focus.value,
                    onStartFocus = ::startFocus,
                    onStopFocus = ::stopFocus,
                    aiSection = {
                        val candidates = remember { aiRepo.discover() }
                        AiChooser(candidates, apps, settings.aiPackage) { pkg, act ->
                            updateSettings { it.copy(aiPackage = pkg, aiActivity = act) }
                        }
                        settings.aiPackage?.let { pkg ->
                            androidx.compose.material3.Text(
                                "Desconectar ${aiRepo.label(pkg)}",
                                color = Color.White.copy(alpha = 0.8f),
                                modifier = androidx.compose.ui.Modifier
                                    .clickable { updateSettings { it.copy(aiPackage = null, aiActivity = null) } }
                                    .padding(vertical = 12.dp),
                            )
                        }
                    },
                    onClose = { screen.value = Screen.Home },
                    renderer = renderer,
                    strokeColor = stroke,
                    startPage = settingsStart.value,
                )
                is Screen.IconPicker -> IconPickerScreen(
                    appLabel = s.entry.label,
                    renderer = renderer,
                    color = 0xFFFFFFFF.toInt(), // prévia sempre legível no fundo escuro
                    assets = assets,
                    onPick = { name ->
                        updateSettings { st ->
                            val o = if (name == null) st.iconOverrides - s.entry.key else st.iconOverrides + (s.entry.key to name)
                            st.copy(iconOverrides = o)
                        }
                        screen.value = Screen.Home
                    },
                )
            }
            }
            }
            }

            // "+ Adicionar" da tela inicial: o mesmo seletor dos Ajustes, na lista do horário de agora
            if (addingFavorites.value) {
                val profile = remember { currentProfile() }
                com.brendon978.menulauncher.settingsui.FavoritesPickerSheet(
                    apps = labeledApps, settings = settings, profile = profile, renderer = renderer, strokeColor = stroke,
                    onApply = { picked ->
                        addingFavorites.value = false
                        updateSettings { st -> st.withPickedFavorites(profile, picked) }
                    },
                    onDismiss = { addingFavorites.value = false },
                )
            }
            // "Bloquear tela" sem o serviço ligado: explica e leva à Acessibilidade
            val lockHelp by com.brendon978.menulauncher.system.LockRequest.showHelp.collectAsState()
            if (lockHelp) com.brendon978.menulauncher.system.LockHelpSheet { com.brendon978.menulauncher.system.LockRequest.showHelp.value = false }

            sheetFor.value?.let { entry ->
                AppActionsSheet(
                    label = entry.label,
                    icon = { com.brendon978.menulauncher.home.AppIcon(entry, settings.iconOverrides[entry.key], stroke, 26.dp, renderer, style = com.brendon978.menulauncher.settings.IconStyle.OUTLINE) },
                    isFavorite = entry.key in settings.activeFavorites(currentProfile()),
                    canUninstall = canUninstall(entry.key),
                    onToggleFavorite = { updateSettings { it.editFavorites(currentProfile()) { f -> FavoritesOps.toggle(f, entry.key) } } },
                    onChangeIcon = { screen.value = Screen.IconPicker(entry) },
                    onAppInfo = { openAppInfo(entry.key) },
                    onUninstall = { uninstall(entry.key) },
                    onDismiss = { sheetFor.value = null },
                    isHidden = entry.key in settings.hiddenApps,
                    folderName = settings.folders.entries.firstOrNull { entry.key in it.value }?.key,
                    onFolder = { foldering.value = entry },
                    onLeaveFolder = { updateSettings { it.copy(folders = com.brendon978.menulauncher.settings.FolderOps.remove(it.folders, entry.key)) } },
                    onRename = { renaming.value = entry },
                    onToggleHidden = {
                        updateSettings { st ->
                            st.copy(hiddenApps = if (entry.key in st.hiddenApps) st.hiddenApps - entry.key else st.hiddenApps + entry.key)
                        }
                    },
                )
            }
            foldering.value?.let { entry ->
                com.brendon978.menulauncher.menu.FolderDialog(
                    existing = settings.folders.keys.toList(),
                    onPick = { name -> updateSettings { it.copy(folders = com.brendon978.menulauncher.settings.FolderOps.put(it.folders, name, entry.key)) } },
                    onDismiss = { foldering.value = null },
                )
            }
            renaming.value?.let { entry ->
                val original = apps.firstOrNull { it.key == entry.key }?.label ?: entry.label
                RenameDialog(
                    original = original,
                    current = settings.customLabels[entry.key] ?: "",
                    onSave = { name ->
                        updateSettings { st ->
                            st.copy(customLabels = if (name.isBlank()) st.customLabels - entry.key else st.customLabels + (entry.key to name.trim()))
                        }
                    },
                    onDismiss = { renaming.value = null },
                )
            }
        }
    }

    /** Abre o app e registra: conta para "mais usados" e para o Glitch notar trabalho. */
    private fun launchCounted(key: com.brendon978.menulauncher.apps.AppKey) {
        com.brendon978.menulauncher.pet.GlitchSignals.lastLaunch = key.packageName to System.currentTimeMillis()
        // o app cresce a partir do item tocado (sem animação se o sistema estiver com elas desligadas)
        val origin = com.brendon978.menulauncher.home.LaunchOrigin.take()
        val options = origin?.takeIf { com.brendon978.menulauncher.home.animationsOn(this) }?.let {
            android.app.ActivityOptions.makeScaleUpAnimation(window.decorView, it.left, it.top, it.width(), it.height()).toBundle()
        }
        appRepo.launch(key, origin, options)
        updateSettings { st -> st.copy(usage = com.brendon978.menulauncher.settings.Usage.bump(st.usage, key)) }
    }

    /** Abrir pelo toque: durante o foco, o que não está liberado fica barrado e o Glitch avisa. */
    private fun openApp(key: AppKey) {
        val now = System.currentTimeMillis()
        val f = focus.value
        if (GlitchFocus.canOpen(f, now, key.packageName, focusAllowed())) {
            launchCounted(key)
            return
        }
        glitchSays(GlitchFocus.blockedLine(f, now, first = focusBlocks == 0, random = kotlin.random.Random))
        focusBlocks++
    }

    /** Segurar: abre as ações do app; durante o foco, segurar um app barrado abre mesmo assim (furou o foco). */
    private fun appLongPress(entry: AppEntry) {
        val now = System.currentTimeMillis()
        if (GlitchFocus.canOpen(focus.value, now, entry.key.packageName, focusAllowed())) {
            sheetFor.value = entry
            return
        }
        lifecycleScope.launch { focusStore.updateFocus { GlitchFocus.breakFocus(it) } }
        GlitchFocusLive.events.tryEmit(FocusEvent.Broke)
        screen.value = Screen.Home
        launchCounted(entry.key)
    }

    private fun focusAllowed(): Set<String> =
        GlitchFocus.allowedPackages(settingsRepo.defaultFavorites(appRepo.apps.value), settingsSnapshot?.focusAllowed.orEmpty())

    /** Com o Glitch na tela, ele fala no balão; na grade (ou com ele desligado), vira Toast. */
    private fun glitchSays(line: String) {
        val s = settingsSnapshot
        if (screen.value == Screen.Home && s != null && s.mode.hasPet && s.showPet && GlitchFocusLive.petsOnScreen > 0) GlitchFocusLive.events.tryEmit(FocusEvent.Say(line))
        else toast(line)
    }

    /** Gesto "Modo foco" e cartão Foco do menu do Glitch: liga o foco ou diz quanto falta. */
    private fun focusShortcut() {
        val now = System.currentTimeMillis()
        if (GlitchFocus.isActive(focus.value, now)) glitchSays("Foco ligado: faltam ${GlitchFocus.remainingText(focus.value, now)}.")
        else startFocus(settingsSnapshot?.focusMinutes ?: 25)
    }

    private fun startFocus(minutes: Int) {
        focusBlocks = 0
        lifecycleScope.launch { focusStore.updateFocus { GlitchFocus.start(it, minutes, System.currentTimeMillis()) } }
        glitchSays("${com.brendon978.menulauncher.pet.FOCUS_START_LINES.random()} ($minutes min)")
    }

    private fun stopFocus() {
        lifecycleScope.launch { focusStore.updateFocus { GlitchFocus.stop(it) } }
    }

    /** Foco: segue o gravado e encerra na hora certa (ou ao voltar, se o launcher estava fechado quando acabou). */
    private fun watchFocus() {
        lifecycleScope.launch { focusStore.focus.collect { focus.value = it } }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                focusStore.focus.map { it.endsAt }.distinctUntilChanged().collectLatest { endsAt ->
                    if (endsAt <= 0L) return@collectLatest
                    kotlinx.coroutines.delay((endsAt - System.currentTimeMillis()).coerceAtLeast(0L))
                    var ended = false
                    focusStore.updateFocus { f -> GlitchFocus.settle(f, System.currentTimeMillis()).also { ended = it.second }.first }
                    if (ended) focusDone()
                }
            }
        }
    }

    private suspend fun focusDone() {
        val s = settingsSnapshot
        if (s != null && s.mode.hasPet && s.showPet && GlitchFocusLive.petsOnScreen > 0) {
            GlitchFocusLive.events.emit(FocusEvent.Done)
            return
        }
        // sem o Glitch na tela, o vínculo sobe direto na memória dele
        val store = com.brendon978.menulauncher.pet.GlitchStore(applicationContext)
        store.save(store.load().let { it.copy(bond = GlitchFocus.bondAfterDone(it.bond)) })
        toast(com.brendon978.menulauncher.pet.FOCUS_DONE_LINES.random())
    }

    private fun runGesture(choice: GestureChoice, torch: com.brendon978.menulauncher.home.Torch?) {
        when (choice.action) {
            GestureAction.NOTIFICATIONS -> expandNotifications()
            GestureAction.SEARCH -> screen.value = Screen.Search
            GestureAction.CAMERA -> runCatching {
                startActivity(Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.onFailure { toast("Não achei o app de câmera") }
            GestureAction.TORCH -> torch?.toggle?.invoke()
            GestureAction.APP -> choice.app?.let { key ->
                if (appRepo.activityInfo(key) == null) toast("Esse app não está mais instalado")
                else runCatching { openApp(key) }
            }
            GestureAction.FOCUS -> focusShortcut()
            GestureAction.LOCK -> com.brendon978.menulauncher.system.LockRequest.run(this)
            GestureAction.NONE -> Unit
        }
    }

    private fun updateSettings(f: (LauncherSettings) -> LauncherSettings) {
        lifecycleScope.launch { settingsRepo.update(f) }
    }

    private fun isMainProfile(key: AppKey) =
        getSystemService(UserManager::class.java).getSerialNumberForUser(Process.myUserHandle()) == key.userSerial

    private fun canUninstall(key: AppKey): Boolean {
        val info = appRepo.activityInfo(key)?.applicationInfo ?: return false
        return isMainProfile(key) && info.flags and ApplicationInfo.FLAG_SYSTEM == 0
    }

    private fun openAppInfo(key: AppKey) {
        val user = appRepo.userOf(key) ?: return
        getSystemService(LauncherApps::class.java)
            .startAppDetailsActivity(android.content.ComponentName(key.packageName, key.activityName), user, null, null)
    }

    private fun uninstall(key: AppKey) {
        startActivity(Intent(Intent.ACTION_DELETE, Uri.parse("package:${key.packageName}")))
    }

    fun requestHomeRole() {
        val rm = getSystemService(RoleManager::class.java)
        if (rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
            @Suppress("DEPRECATION")
            startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQUEST_HOME)
        } else {
            startActivity(Intent(android.provider.Settings.ACTION_HOME_SETTINGS))
        }
    }

    // print da tela inicial: o Glitch faz pose
    private val screenCapture = ScreenCaptureCallback {
        com.brendon978.menulauncher.pet.GlitchSignals.screenshots.tryEmit(Unit)
    }

    override fun onStart() {
        super.onStart()
        registerScreenCaptureCallback(mainExecutor, screenCapture)
        // acessibilidade só no instante do bloqueio: o Nubank fecha com ela ligada
        com.brendon978.menulauncher.system.LockToggle.release(this)
    }

    override fun onStop() {
        unregisterScreenCaptureCallback(screenCapture)
        com.brendon978.menulauncher.system.LockToggle.release(this)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        musicRepo.refresh()
        isDefaultHome.value = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)
        hasMusicAccess.value = musicRepo.hasAccess()
        hasUsageStats.value = hasUsageAccess(this)
        rotateWallpaperIfDue()
    }

    /** Tempo de tela: só com a opção ligada e o launcher visível, no máximo uma consulta por minuto. */
    private fun watchScreenTime() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                settingsRepo.settings.map { it.showScreenTime }.distinctUntilChanged().collectLatest { on ->
                    if (!on) {
                        screenTime.value = null
                        screenTimeQueried = 0
                        return@collectLatest
                    }
                    while (true) {
                        refreshScreenTime()
                        kotlinx.coroutines.delay(SCREEN_TIME_MIN_GAP)
                    }
                }
            }
        }
    }

    private suspend fun refreshScreenTime() {
        if (!hasUsageAccess(this)) {
            screenTime.value = null
            return
        }
        val now = System.currentTimeMillis()
        if (!shouldRefreshScreenTime(now, screenTimeQueried)) return
        screenTimeQueried = now
        val millis = withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { queryScreenMillis(applicationContext, now) }.getOrNull() }
        screenTime.value = millis?.let { formatScreenTime(it) }
        if (millis != null) commentScreenTime(millis, now)
    }

    /** Passou de 2h, 4h ou 6h: o Glitch comenta, uma vez por limite por dia (só com ele à vista). */
    private suspend fun commentScreenTime(millis: Long, now: Long) {
        val s = settingsSnapshot ?: return
        if (screen.value != Screen.Home || !s.mode.hasPet || !s.showPet || GlitchFocusLive.petsOnScreen == 0) return
        val nag = focusStore.screenNag().forDay(com.brendon978.menulauncher.pet.todayInt(now))
        val limit = screenTimeLimitToComment(millis / 60_000, nag.commented) ?: return
        focusStore.saveScreenNag(nag.mark(limit))
        GlitchFocusLive.events.emit(FocusEvent.Say(screenTimeLine(limit, kotlin.random.Random), 3_500))
    }

    private var rotating = false

    /** Papel de parede que muda: sem serviço em segundo plano, só confere ao voltar para a tela inicial. */
    private fun rotateWallpaperIfDue() {
        if (rotating || screen.value != Screen.Home) return
        rotating = true
        lifecycleScope.launch {
            try {
                val s = settingsRepo.settings.first()
                val now = System.currentTimeMillis()
                if (!rotationDue(s.wallpaperInterval, s.wallpaperFolder, s.wallpaperLastChange, now)) return@launch
                // marca antes: pasta com problema é tentada uma vez por intervalo, não a cada volta
                settingsRepo.update { it.copy(wallpaperLastChange = now) }
                val applied = runCatching {
                    WallpaperApplier(applicationContext).applyNextFromFolder(s.wallpaperFolder, s.wallpaperLastImage)
                }.getOrNull()
                if (applied != null) settingsRepo.update { it.copy(wallpaperLastImage = applied) }
            } finally {
                rotating = false
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun AiOverlay(settings: LauncherSettings, apps: List<AppEntry>, stroke: Int) {
        val pkg = settings.aiPackage ?: return
        val activity = settings.aiActivity ?: return
        val px = with(androidx.compose.ui.platform.LocalDensity.current) { 34.dp.roundToPx() }
        val symbol by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, pkg, activity, stroke, apps) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                aiRepo.symbol(pkg, activity, px, stroke)?.asImageBitmap()
                    ?: apps.firstOrNull { it.key.packageName == pkg }?.let { renderer.iconFor(it, null, px, stroke) }
            }
        }
        AiSymbol(
            symbol = symbol,
            color = Color(stroke),
            xFraction = settings.aiX,
            yFraction = settings.aiY,
            listening = listening.value,
            onTap = { aiRepo.open(pkg, activity) },
            onHoldStart = { startListening(pkg, activity) },
            onHoldEnd = { if (listening.value) voice.stop() },
            onMoved = { x, y -> updateSettings { it.copy(aiX = clampFraction(x), aiY = clampFraction(y)) } },
        )
    }

    private fun startListening(pkg: String, activity: String) {
        if (holdAction(aiRepo.acceptsCommands(pkg)) == HoldAction.OPEN) {
            aiRepo.open(pkg, activity)
            return
        }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
            return
        }
        listening.value = true
        window.decorView.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        voice.start { text ->
            listening.value = false
            if (text == null) {
                toast("Não entendi")
            } else if (aiRepo.sendCommand(pkg, text)) {
                toast("${aiRepo.label(pkg)}: $text")
            } else {
                toast("${aiRepo.label(pkg)} não recebe comandos")
            }
        }
    }

    /** Falar com a IA pelo Glitch: ele mostra que ouviu e a resposta volta no balão. */
    private fun talkThroughGlitch() {
        val pkg = settingsSnapshot?.aiPackage ?: return
        val talk = com.brendon978.menulauncher.pet.GlitchTalk.state
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            micPermission.launch(android.Manifest.permission.RECORD_AUDIO)
            return
        }
        talk.value = "Ouvindo..."
        lifecycleScope.launch {
            kotlinx.coroutines.delay(15_000)
            if (talk.value == "Ouvindo...") { voice.cancel(); talk.value = null } // o microfone não entregou nada
        }
        voice.start { text ->
            if (text == null || !aiRepo.sendCommand(pkg, text)) {
                talk.value = null
                toast("Não entendi")
                return@start
            }
            talk.value = "Pensando..."
            lifecycleScope.launch {
                kotlinx.coroutines.delay(25_000)
                if (talk.value == "Pensando...") talk.value = null // a IA não respondeu
            }
        }
    }

    private var settingsSnapshot: LauncherSettings? = null

    private fun toast(msg: String) = android.widget.Toast.makeText(this, msg, android.widget.Toast.LENGTH_SHORT).show()

    private var petDebug: android.content.BroadcastReceiver? = null

    /** Abre a cortina de notificações (API escondida do sistema; precisa de EXPAND_STATUS_BAR). */
    @android.annotation.SuppressLint("WrongConstant")
    private fun expandNotifications() {
        runCatching {
            val sb = getSystemService("statusbar")
            sb.javaClass.getMethod("expandNotificationsPanel").invoke(sb)
        }
    }

    override fun onDestroy() {
        petDebug?.let { unregisterReceiver(it) }
        appRepo.close()
        musicRepo.close()
        voice.cancel()
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Botão home com o launcher já aberto: fecha menus e volta para os favoritos.
        sheetFor.value = null
        screen.value = Screen.Home
        resetSignal.intValue++
    }

    private companion object {
        const val REQUEST_HOME = 1
    }
}
