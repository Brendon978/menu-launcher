package com.brendon978.menulauncher.settingsui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.pet.Accessory
import com.brendon978.menulauncher.pet.ROBOT_ASPECT
import com.brendon978.menulauncher.pet.RobotPose
import com.brendon978.menulauncher.pet.drawRobot
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.pet.FOCUS_MINUTES
import com.brendon978.menulauncher.pet.FocusState
import com.brendon978.menulauncher.pet.GlitchFocus
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.Type
import com.brendon978.menulauncher.ui.themed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tudo do Glitch: mostrar, jeito dele, sobre você, visitas, modo foco e zerar.
 * Com ele escondido só sobra o foco (o foco vale mesmo com ele desligado ou na grade; aí o aviso sai num Toast).
 */
@Composable
internal fun GlitchPage(
    settings: LauncherSettings,
    apps: Map<AppKey, AppEntry>,
    visitColor: Color,
    accent: Color,
    focus: FocusState,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onStartFocus: (Int) -> Unit,
    onStopFocus: () -> Unit,
    onOpenStudio: () -> Unit,
) {
    val tint = SettingsPage.GLITCH.tint
    if (settings.showPet) StudioEntry(settings, visitColor, onOpenStudio)
    SettingsGroup("Na tela inicial") {
        SwitchItem("showPet", Pic.ROBOT, tint, accent, settings.showPet) { v -> onChange { it.copy(showPet = v) } }
        if (settings.showPet) {
            RowDivider()
            SwitchItem("comments", Pic.CHAT, tint, accent, settings.glitchComments) { v -> onChange { it.copy(glitchComments = v) } }
            RowDivider()
            SwitchItem("mischief", Pic.SMILE, tint, accent, settings.glitchMischief) { v -> onChange { it.copy(glitchMischief = v) } }
        }
    }
    if (settings.showPet) {
        SettingsGroup("Agora") {
            GroupBlock(id = "glitchNow") { GlitchPanel() }
        }
        SettingsGroup("Sobre você") {
            GroupBlock(id = "birthday") {
                var birthdayText by rememberSaveable { mutableStateOf(settings.birthday) }
                OutlinedTextField(
                    value = birthdayText,
                    onValueChange = { v ->
                        birthdayText = v
                        if (v.isBlank() || com.brendon978.menulauncher.pet.parseBirthday(v) != null) onChange { it.copy(birthday = v.trim()) }
                    },
                    singleLine = true,
                    label = { Text("Seu aniversário (dia/mês)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            GroupBlock(id = "weather") {
                var cityText by rememberSaveable { mutableStateOf(settings.weatherCity) }
                OutlinedTextField(
                    value = cityText,
                    onValueChange = { v -> cityText = v; onChange { it.copy(weatherCity = v) } },
                    singleLine = true,
                    label = { Text("Sua cidade, para o clima (opcional)") },
                    supportingText = { Text("Só o nome da cidade vai para o Open-Meteo. Vazio, ele não consulta nada.") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        SettingsGroup("Visitas") {
            GroupBlock(id = "visits") { VisitsSection(visitColor, settings.glitchAccessory, settings.glitchBuddy, settings.glitchLook, settings.glitchName) }
        }
    }
    FocusGroup(settings, apps, focus, accent, onChange, onStartFocus, onStopFocus)
    if (settings.showPet) {
        SettingsGroup("Memória") { GlitchReset() }
    }
}

/** Primeiro item grande da seção: o Glitch em miniatura, com o visual de agora, abre o Estúdio. */
@Composable
private fun StudioEntry(settings: LauncherSettings, color: Color, onOpen: () -> Unit) {
    val item = SettingsCatalog["studio"]
    val accessory = runCatching { Accessory.valueOf(settings.glitchAccessory) }.getOrDefault(Accessory.NONE)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(top = Space.m)
            .fillMaxWidth()
            .settingAnchor("studio")
            .background(Surfaces.card, Shapes.l)
            .border(1.dp, Surfaces.border, Shapes.l)
            .clickable(onClick = onOpen)
            .padding(Space.m),
    ) {
        Box(Modifier.size(72.dp, 88.dp).background(SettingsPage.GLITCH.tint.copy(alpha = .14f), Shapes.m), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(52.dp, 74.dp)) {
                val h = size.height
                val w = h * ROBOT_ASPECT
                translate((size.width - w) / 2f, 0f) { drawRobot(color, RobotPose(accessory = accessory), h, settings.glitchLook.copy(scale = 1f)) }
            }
        }
        Spacer(Modifier.width(Space.m))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = Type.body.themed().copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold), color = Ink.primary)
            Text(item.hint, style = Type.caption.themed(), color = Ink.secondary)
        }
        Chevron()
    }
}

/** Rótulo com ícone em cima de um seletor livre dentro do grupo. */
@Composable
internal fun BlockLabel(pic: Pic, tint: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        PicBlock(pic, tint, 28.dp)
        Text(text, style = Type.body.themed(), color = Ink.primary, modifier = Modifier.padding(start = 12.dp))
    }
}

/** Modo foco: duração, começar/parar e os apps que continuam abrindo. */
@Composable
private fun FocusGroup(
    settings: LauncherSettings,
    apps: Map<AppKey, AppEntry>,
    focus: FocusState,
    accent: Color,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onStartFocus: (Int) -> Unit,
    onStopFocus: () -> Unit,
) {
    val tint = SettingsPage.GLITCH.tint
    // o tempo que falta anda sozinho enquanto os Ajustes estão abertos
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val active = GlitchFocus.isActive(focus, now)
    LaunchedEffect(active, focus.endsAt) {
        while (true) { now = System.currentTimeMillis(); delay(1_000) }
    }
    SettingsGroup("Modo foco") {
        GroupBlock(id = "focus") {
            BlockLabel(Pic.TARGET, tint, "Modo foco")
            Text(
                "O Glitch fica de guarda e barra os apps que não estão liberados. Segurar um app barrado abre mesmo assim. Também dá para ligar por um gesto (Gestos e atalhos).",
                style = Type.caption.themed(), color = Ink.secondary,
            )
            if (!active) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FOCUS_MINUTES.forEach { m ->
                        val sel = settings.focusMinutes == m
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .background(if (sel) Color.White.copy(alpha = .08f) else Surfaces.raised, RoundedCornerShape(14.dp))
                                .border(if (sel) 2.dp else 1.dp, if (sel) accent else Surfaces.border, RoundedCornerShape(14.dp))
                                .clickable { onChange { it.copy(focusMinutes = m) } },
                        ) { Text("$m min", color = Ink.primary.copy(alpha = if (sel) 1f else .7f), fontSize = 13.sp) }
                    }
                }
            }
            if (focus.completed > 0 || focus.broken > 0) {
                Text(
                    "Focos concluídos: ${focus.completed}" + if (focus.broken > 0) " · furados: ${focus.broken}" else "",
                    style = Type.caption.themed(), color = Ink.secondary,
                )
            }
        }
        RowDivider()
        if (active) {
            SettingRow(Pic.TIMER, tint, "Parar o foco", "Faltam ${GlitchFocus.clock(focus, now)}", onClick = onStopFocus) { Chevron() }
        } else {
            SettingRow(Pic.TIMER, tint, "Começar foco de ${settings.focusMinutes} min", "O Glitch avisa quando acabar.", onClick = { onStartFocus(settings.focusMinutes) }) { Chevron() }
        }
    }
    var picking by remember { mutableStateOf(false) }
    SettingsGroup("Liberados no foco") {
        GroupBlock(id = "focusAllowed") {
            Text("Telefone, Mensagens e Câmera sempre abrem.", style = Type.caption.themed(), color = Ink.secondary)
        }
        settings.focusAllowed.sortedBy { apps[it]?.label?.lowercase() ?: it.packageName }.forEach { key ->
            RowDivider()
            SettingRow(Pic.CHECK, tint, apps[key]?.label ?: key.packageName, null) {
                SmallButton("✕", enabled = true) { onChange { it.copy(focusAllowed = it.focusAllowed - key) } }
            }
        }
        RowDivider()
        SettingRow(Pic.LIST, tint, "Liberar um app", null, onClick = { picking = true }) { Chevron() }
    }
    if (picking) {
        AppPickerSheet(apps.values.filter { it.key !in settings.focusAllowed }, title = "Liberar no foco", onDismiss = { picking = false }) { entry ->
            picking = false
            onChange { it.copy(focusAllowed = it.focusAllowed + entry.key) }
        }
    }
}

/** O cérebro do Glitch ao vivo: o que ele está fazendo, as vontades e o vínculo com você. */
@Composable
internal fun GlitchPanel() {
    val snap by com.brendon978.menulauncher.pet.GlitchLive.state.collectAsState()
    val s = snap
    if (s == null) {
        Text("Abra a tela inicial (em qualquer modo menos a grade) para acordar o Glitch.", color = Color.White.copy(alpha = .6f), fontSize = 13.sp)
        return
    }
    Text(s.doing, color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(bottom = 6.dp))
    Bar("Energia", s.drives.energy)
    Bar("Tédio", s.drives.boredom)
    Bar("Carência", s.drives.longing)
    Bar("Curiosidade", s.drives.curiosity)
    Bar("Irritação", s.irritation.coerceIn(0f, 1f))
    Bar("Vínculo com você", s.bond)
    if (s.diary.isNotBlank()) {
        Text("Diário de hoje", color = Color.White.copy(alpha = .55f), fontSize = 13.sp, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
        Text("“${s.diary}”", color = Color.White, fontSize = 14.sp)
    }
}

@Composable
private fun Bar(label: String, value: Float) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = Color.White.copy(alpha = .75f), fontSize = 13.sp, modifier = Modifier.width(130.dp))
        Box(Modifier.weight(1f).height(8.dp).background(Color.White.copy(alpha = .12f), RoundedCornerShape(4.dp))) {
            Box(Modifier.fillMaxWidth(value.coerceIn(0f, 1f)).height(8.dp).background(SettingsPage.GLITCH.tint.copy(alpha = .85f), RoundedCornerShape(4.dp)))
        }
        Text("${(value * 100).toInt()}%", color = Color.White.copy(alpha = .6f), fontSize = 12.sp, modifier = Modifier.width(44.dp).padding(start = 8.dp))
    }
}

/** Volta o Glitch ao zero: vontades, vínculo, diário, aprendizado, rancor e protestos. Acessório e ajustes ficam. */
@Composable
private fun GlitchReset() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }
    NavItem("glitchReset", Pic.TRASH, Color(0xFFFF6B6B)) { asking = true }
    if (asking) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text("Zerar o Glitch?") },
            text = { Text("Ele esquece tudo: vínculo, vontades, diário, o que aprendeu e o que você aprontou. Não dá para desfazer.") },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    asking = false
                    scope.launch {
                        val live = com.brendon978.menulauncher.pet.GlitchLive
                        live.importing = true // o Glitch da tela não pode salvar por cima
                        com.brendon978.menulauncher.pet.GlitchStore(context.applicationContext)
                            .save(com.brendon978.menulauncher.pet.GlitchMemory(lastSeen = System.currentTimeMillis()))
                        (context as? android.app.Activity)?.recreate()
                    }
                }) { Text("Zerar") }
            },
            dismissButton = { androidx.compose.material3.TextButton(onClick = { asking = false }) { Text("Cancelar") } },
        )
    }
}
