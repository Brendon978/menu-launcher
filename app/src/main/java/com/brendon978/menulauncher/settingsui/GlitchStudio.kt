package com.brendon978.menulauncher.settingsui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.pet.Accessory
import com.brendon978.menulauncher.pet.AntennaStyle
import com.brendon978.menulauncher.pet.BodyShape
import com.brendon978.menulauncher.pet.Buddy
import com.brendon978.menulauncher.pet.EyeStyle
import com.brendon978.menulauncher.pet.Face
import com.brendon978.menulauncher.pet.GLITCH_DEFAULT_NAME
import com.brendon978.menulauncher.pet.GlitchLive
import com.brendon978.menulauncher.pet.GlitchLook
import com.brendon978.menulauncher.pet.GlitchProgress
import com.brendon978.menulauncher.pet.GlitchStore
import com.brendon978.menulauncher.pet.GlitchTraits
import com.brendon978.menulauncher.pet.LOOK_SCALE_MAX
import com.brendon978.menulauncher.pet.LOOK_SCALE_MIN
import com.brendon978.menulauncher.pet.ROBOT_ASPECT
import com.brendon978.menulauncher.pet.RobotPose
import com.brendon978.menulauncher.pet.VISIT_NAME_MAX
import com.brendon978.menulauncher.pet.clampLookScale
import com.brendon978.menulauncher.pet.drawBuddy
import com.brendon978.menulauncher.pet.drawRobot
import com.brendon978.menulauncher.pet.glitchName
import com.brendon978.menulauncher.pet.isUnlocked
import com.brendon978.menulauncher.pet.lockText
import com.brendon978.menulauncher.pet.unlockProgress
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.Type
import com.brendon978.menulauncher.ui.themed
import kotlin.math.abs
import kotlin.math.sin

/** Abas do Estúdio, na ordem; [ids] são as opções da busca que abrem cada aba. */
internal enum class StudioTab(val label: String, val pic: Pic, val ids: Set<String>) {
    BODY("Corpo", Pic.ROBOT, setOf("studioBody")),
    FACE("Rosto", Pic.SMILE, setOf("studioFace")),
    COLORS("Cores", Pic.PALETTE, setOf("studioColors")),
    ACCESSORY("Acessórios", Pic.HAT, setOf("accessory")),
    BUDDY("Bichinho", Pic.PAW, setOf("buddy")),
    TRAITS("Jeito de ser", Pic.PULSE, setOf("traits", "glitchName")),
}

/** Cores do Glitch: as do traço e mais algumas vivas. */
private val STUDIO_COLORS: List<Int> = (COLOR_CHOICES + listOf(
    0xFFFF6B6B, 0xFFFF5C8A, 0xFFFF7A1A, 0xFFFFD166, 0xFF8FD3B6, 0xFF5CE1E6, 0xFFA0C4FF, 0xFFC8A2FF,
).map { it.toInt() }).distinct()

/**
 * Estúdio do Glitch: ele grande e animado no meio e as abas embaixo, tudo por miniatura.
 * Cada troca grava na hora e ele comemora; "Restaurar padrão" volta ao Glitch de sempre.
 */
@Composable
internal fun GlitchStudio(
    settings: LauncherSettings,
    color: Color,
    accent: Color,
    focusDone: Int,
    target: String?,
    onBack: () -> Unit,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(StudioTab.entries.firstOrNull { target in it.ids } ?: StudioTab.BODY) }
    var resetting by remember { mutableStateOf(false) }
    val look = settings.glitchLook
    val accessory = runCatching { Accessory.valueOf(settings.glitchAccessory) }.getOrDefault(Accessory.NONE)
    val buddy = runCatching { Buddy.valueOf(settings.glitchBuddy) }.getOrDefault(Buddy.NONE)
    val progress = rememberProgress(focusDone)
    fun setLook(f: (GlitchLook) -> GlitchLook) = onChange { it.copy(glitchLook = f(it.glitchLook)) }

    Column(Modifier.fillMaxSize().padding(horizontal = Space.l)) {
        PageHeader(SettingsPage.STUDIO.title, onBack)
        Stage(color, look, accessory, buddy, settings.glitchName, reactTo = listOf(look, accessory, buddy, settings.glitchTraits))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = Space.s),
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            StudioTab.entries.forEach { t -> TabChip(t, t == tab, accent) { tab = t } }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            when (tab) {
                StudioTab.BODY -> BodyTab(color, look, accessory, accent, ::setLook)
                StudioTab.FACE -> FaceTab(color, look, accessory, accent, ::setLook)
                StudioTab.COLORS -> ColorsTab(color, look, accessory, ::setLook)
                StudioTab.ACCESSORY -> AccessoryTab(color, look, accessory, progress, accent) { a ->
                    onChange { it.copy(glitchAccessory = a.name) }
                }
                StudioTab.BUDDY -> BuddyTab(color, look, buddy, accent) { b -> onChange { it.copy(glitchBuddy = b.name) } }
                StudioTab.TRAITS -> TraitsTab(settings, accent, onChange)
            }
            Spacer(Modifier.height(Space.s))
            Text(
                "Restaurar padrão",
                style = Type.body.themed(),
                color = Color(0xFFFF6B6B),
                modifier = Modifier.clip(Shapes.s).clickable { resetting = true }.padding(vertical = Space.m, horizontal = Space.xs),
            )
        }
    }
    if (resetting) {
        AlertDialog(
            onDismissRequest = { resetting = false },
            title = { Text("Restaurar o padrão?") },
            text = { Text("Volta corpo, rosto, cores, acessório, bichinho, nome e jeito de ser ao Glitch de sempre. Vínculo e recordes ficam.") },
            confirmButton = {
                TextButton(onClick = {
                    resetting = false
                    val d = LauncherSettings()
                    onChange {
                        it.copy(
                            glitchLook = d.glitchLook, glitchTraits = d.glitchTraits, glitchName = d.glitchName,
                            glitchAccessory = d.glitchAccessory, glitchBuddy = d.glitchBuddy,
                        )
                    }
                }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { resetting = false }) { Text("Cancelar") } },
        )
    }
}

/** Focos, vínculo e recordes para os cadeados: o vínculo vivo, se ele estiver na tela, vale mais que o gravado. */
@Composable
private fun rememberProgress(focusDone: Int): GlitchProgress {
    val context = LocalContext.current
    val memory by produceState<com.brendon978.menulauncher.pet.GlitchMemory?>(null) {
        value = runCatching { GlitchStore(context.applicationContext).load() }.getOrNull()
    }
    val live by GlitchLive.state.collectAsState()
    val m = memory
    return GlitchProgress(
        focusDone = focusDone,
        bond = maxOf(live?.bond ?: 0f, m?.bond ?: 0f),
        memoryBest = m?.memoryBest ?: 0,
        flyBest = m?.flyBest ?: 0,
    )
}

// ---- palco ----

/** O Glitch grande, piscando e olhando em volta; a cada troca ([reactTo]) ele pula de alegria. */
@Composable
private fun Stage(color: Color, look: GlitchLook, accessory: Accessory, buddy: Buddy, name: String, reactTo: Any) {
    var t by remember { mutableFloatStateOf(0f) }
    var cheerAt by remember { mutableFloatStateOf(-10f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        val start = withFrameMillis { it }
        while (true) withFrameMillis { t = (it - start) / 1000f }
    }
    LaunchedEffect(reactTo) {
        if (first) first = false else cheerAt = t
    }
    Column(
        Modifier.fillMaxWidth().background(Surfaces.card, Shapes.l).border(1.dp, Surfaces.border, Shapes.l).padding(vertical = Space.m),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(Modifier.fillMaxWidth().height(210.dp)) {
            val now = t
            val k = now - cheerAt
            val cheering = k in 0f..1.1f
            val wave = sin(now * 14f)
            val pose = if (cheering) {
                RobotPose(Face.BLISS, armL = 120f + 18f * wave, armR = -120f - 18f * wave, lift = 10f * abs(sin(k * 9f)), phase = now)
            } else {
                // pisca a cada ~3 s e olha em volta devagar
                val blink = if (now % 3.3f < .13f) .1f else 1f
                RobotPose(
                    Face.NORMAL, armL = 6f * sin(now * 1.6f), armR = -6f * sin(now * 1.6f),
                    blink = blink, lookX = sin(now * .7f) * .9f, lookY = sin(now * .45f) * .35f, phase = now,
                )
            }.copy(accessory = accessory)
            // o maior tamanho ocupa o palco; os outros ficam proporcionais
            val h = size.height * .9f * clampLookScale(look.scale) / LOOK_SCALE_MAX
            val w = h * ROBOT_ASPECT
            val x = (size.width - w) / 2f - (if (buddy != Buddy.NONE) w * .25f else 0f)
            val y = size.height - h
            translate(x, y) { drawRobot(color, pose, h, look) }
            drawStudioBuddy(color, buddy, x, y, w, h, now)
        }
        Text(name, style = Type.title.themed(), color = Ink.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun DrawScope.drawStudioBuddy(color: Color, buddy: Buddy, x: Float, y: Float, w: Float, h: Float, t: Float) {
    when (buddy) {
        Buddy.DRONE -> drawBuddy(color, buddy, Offset(x + w * 1.45f, y + h * .2f + sin(t * 2.4f) * h * .03f), h / 170f, t)
        Buddy.CAT -> drawBuddy(color, buddy, Offset(x + w * 1.4f, y + h * .93f), h / 170f, t)
        Buddy.NONE -> Unit
    }
}

@Composable
private fun TabChip(t: StudioTab, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(if (selected) Surfaces.raised else Surfaces.card, Shapes.s)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Surfaces.border, Shapes.s)
            .clickable(onClick = onClick)
            .padding(start = Space.s, end = Space.m, top = 6.dp, bottom = 6.dp),
    ) {
        PicBlock(t.pic, SettingsPage.GLITCH.tint, 26.dp)
        Spacer(Modifier.width(Space.s))
        Text(t.label, style = Type.body.themed().copy(fontSize = 14.sp), color = Ink.primary.copy(alpha = if (selected) 1f else .75f))
    }
}

// ---- miniaturas ----

/** Cartãozinho com o Glitch em miniatura vestindo a opção; [locked] mostra o cadeado e a condição. */
@Composable
private fun LookTile(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    locked: String? = null,
    lockedProgress: String? = null,
    onClick: () -> Unit,
    draw: DrawScope.() -> Unit,
) {
    Column(
        modifier
            .width(96.dp)
            .background(if (selected) Surfaces.raised else Surfaces.card, Shapes.m)
            .border(if (selected) 2.dp else 1.dp, if (selected) accent else Surfaces.border, Shapes.m)
            .clickable(enabled = locked == null, onClick = onClick)
            .padding(Space.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.fillMaxWidth().height(84.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().clipToBounds()) { draw() }
            if (locked != null) {
                Box(Modifier.fillMaxSize().background(Surfaces.card.copy(alpha = .55f)))
                PicBlock(Pic.LOCK, Ink.primary, 30.dp)
            }
        }
        Text(
            label, style = Type.caption.themed(), color = Ink.primary.copy(alpha = if (locked == null) 1f else .6f),
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp),
        )
        if (locked != null) {
            Text(locked, style = Type.caption.themed().copy(fontSize = 10.sp, lineHeight = 13.sp), color = Ink.secondary, textAlign = TextAlign.Center)
            lockedProgress?.let { Text(it, style = Type.caption.themed().copy(fontSize = 10.sp), color = Ink.secondary) }
        }
    }
}

/** O Glitch parado e centrado no cartãozinho. */
private fun DrawScope.miniRobot(color: Color, look: GlitchLook, accessory: Accessory, pose: RobotPose = RobotPose(), fill: Float = 1.02f) {
    // a miniatura sempre no tamanho cheio do cartão: o que muda é o corpo, não a escala
    val h = size.height * fill
    val w = h * ROBOT_ASPECT
    translate((size.width - w) / 2f, size.height - h) { drawRobot(color, pose.copy(accessory = accessory), h, look) }
}

@Composable
private fun TileGrid(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) { content() }
}

@Composable
private fun TabSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        GroupTitle(title)
        content()
    }
}

// ---- abas ----

@Composable
private fun BodyTab(color: Color, look: GlitchLook, accessory: Accessory, accent: Color, setLook: ((GlitchLook) -> GlitchLook) -> Unit) {
    TabSection("Corpo") {
        TileGrid {
            BodyShape.entries.forEach { b ->
                LookTile(b.label, look.body == b, accent, onClick = { setLook { it.copy(body = b) } }) {
                    miniRobot(color, look.copy(body = b, scale = 1f), accessory)
                }
            }
        }
    }
    TabSection("Antena") {
        TileGrid {
            AntennaStyle.entries.forEach { a ->
                LookTile(a.label, look.antenna == a, accent, onClick = { setLook { it.copy(antenna = a) } }) {
                    miniRobot(color, look.copy(antenna = a, scale = 1f), Accessory.NONE)
                }
            }
        }
    }
    TabSection("Tamanho na tela") {
        SettingsGroup(null) {
            GroupBlock {
                Text("${(clampLookScale(look.scale) * 100).toInt()}%", style = Type.body.themed(), color = Ink.primary)
                StudioSlider(look.scale, LOOK_SCALE_MIN..LOOK_SCALE_MAX, accent, steps = 9) { v ->
                    setLook { it.copy(scale = clampLookScale(Math.round(v * 20f) / 20f)) }
                }
            }
        }
    }
}

@Composable
private fun FaceTab(color: Color, look: GlitchLook, accessory: Accessory, accent: Color, setLook: ((GlitchLook) -> GlitchLook) -> Unit) {
    TabSection("Olhos") {
        TileGrid {
            EyeStyle.entries.forEach { e ->
                LookTile(e.label, look.eyes == e, accent, onClick = { setLook { it.copy(eyes = e) } }) {
                    // de perto: só a cabeça interessa, então a miniatura é maior e cortada embaixo
                    val h = size.height * 1.75f
                    val w = h * ROBOT_ASPECT
                    translate((size.width - w) / 2f, -h * .01f) {
                        drawRobot(color, RobotPose(accessory = accessory), h, look.copy(eyes = e, scale = 1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ColorsTab(color: Color, look: GlitchLook, accessory: Accessory, setLook: ((GlitchLook) -> GlitchLook) -> Unit) {
    ColorChoice("Contorno", look.outline) { c -> setLook { it.copy(outline = c) } }
    ColorChoice("Olhos", look.eyeColor) { c -> setLook { it.copy(eyeColor = c) } }
    ColorChoice("Detalhes (antena, luzes, acessório)", look.detail) { c -> setLook { it.copy(detail = c) } }
}

/** "Seguir o tema" (a cor do traço) ou uma das bolinhas. */
@Composable
private fun ColorChoice(title: String, selected: Int?, onPick: (Int?) -> Unit) {
    TabSection(title) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Chip("Seguir o tema", selected == null) { onPick(null) }
            STUDIO_COLORS.forEach { c ->
                Box(
                    Modifier
                        .size(36.dp)
                        .background(Color(c), CircleShape)
                        .border(if (c == selected) 3.dp else 1.dp, Color.White.copy(alpha = if (c == selected) 1f else .3f), CircleShape)
                        .clickable { onPick(c) },
                )
            }
        }
    }
}

@Composable
private fun AccessoryTab(color: Color, look: GlitchLook, accessory: Accessory, progress: GlitchProgress, accent: Color, onPick: (Accessory) -> Unit) {
    TabSection("Acessórios") {
        TileGrid {
            Accessory.entries.filter { it.choosable }.forEach { a ->
                val open = isUnlocked(a, progress)
                LookTile(
                    a.label, accessory == a, accent,
                    locked = if (open) null else lockText(a),
                    lockedProgress = if (open) null else unlockProgress(a, progress),
                    onClick = { onPick(a) },
                ) { miniRobot(color, look.copy(scale = 1f), a, fill = .86f) }
            }
        }
    }
}

@Composable
private fun BuddyTab(color: Color, look: GlitchLook, buddy: Buddy, accent: Color, onPick: (Buddy) -> Unit) {
    TabSection("Bichinho") {
        TileGrid {
            Buddy.entries.forEach { b ->
                LookTile(b.label, buddy == b, accent, onClick = { onPick(b) }) {
                    val h = size.height * .8f
                    val w = h * ROBOT_ASPECT
                    val x = size.width * .08f
                    val y = size.height - h
                    translate(x, y) { drawRobot(color, RobotPose(), h, look.copy(scale = 1f)) }
                    when (b) {
                        Buddy.DRONE -> drawBuddy(color, b, Offset(x + w * 1.35f, y + h * .25f), h / 170f, 0f)
                        Buddy.CAT -> drawBuddy(color, b, Offset(x + w * 1.35f, y + h * .93f), h / 170f, 0f)
                        Buddy.NONE -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun TraitsTab(settings: LauncherSettings, accent: Color, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    TabSection("Nome") {
        var nameText by rememberSaveable { mutableStateOf(if (settings.glitchName == GLITCH_DEFAULT_NAME) "" else settings.glitchName) }
        // "Restaurar padrão" (ou outra tela) mudou o nome por fora: o campo acompanha
        LaunchedEffect(settings.glitchName) {
            if (glitchName(nameText) != settings.glitchName) nameText = if (settings.glitchName == GLITCH_DEFAULT_NAME) "" else settings.glitchName
        }
        OutlinedTextField(
            value = nameText,
            onValueChange = { v ->
                nameText = v.take(VISIT_NAME_MAX)
                onChange { it.copy(glitchName = glitchName(nameText)) }
            },
            singleLine = true,
            placeholder = { Text(GLITCH_DEFAULT_NAME) },
            supportingText = { Text("Aparece nas falas, no menu dele, no título dos Ajustes e nas visitas.") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
    val t = settings.glitchTraits
    fun set(f: (GlitchTraits) -> GlitchTraits) = onChange { it.copy(glitchTraits = f(it.glitchTraits)) }
    TabSection("Jeito de ser") {
        SettingsGroup(null) {
            TraitBlock("Falante", "Calado", "Tagarela", "Quantas vezes ele fala sozinho e comenta o app de onde você voltou.", t.chatty, accent) { v -> set { it.copy(chatty = v) } }
            RowDivider()
            TraitBlock("Travesso", "Comportado", "Peste", "Chance de colar bilhete, entortar o relógio e empurrar favorito.", t.naughty, accent) { v -> set { it.copy(naughty = v) } }
            RowDivider()
            TraitBlock("Energia", "Calmo", "Elétrico", "Ritmo das vontades: com mais energia ele se entedia e muda de ideia mais rápido, e cansa mais devagar.", t.energy, accent) { v -> set { it.copy(energy = v) } }
        }
        Text("No meio é o jeito de sempre.", style = Type.caption.themed(), color = Ink.secondary, modifier = Modifier.padding(top = Space.s, start = Space.xs))
    }
}

@Composable
private fun TraitBlock(title: String, low: String, high: String, hint: String, value: Float, accent: Color, onValue: (Float) -> Unit) {
    GroupBlock {
        Text(title, style = Type.body.themed(), color = Ink.primary)
        Text(hint, style = Type.caption.themed(), color = Ink.secondary)
        StudioSlider(value, 0f..1f, accent, steps = 9) { v -> onValue(Math.round(v * 10f) / 10f) }
        Row(Modifier.fillMaxWidth()) {
            Text(low, style = Type.caption.themed(), color = Ink.secondary, modifier = Modifier.weight(1f))
            Text(high, style = Type.caption.themed(), color = Ink.secondary)
        }
    }
}

@Composable
private fun StudioSlider(value: Float, range: ClosedFloatingPointRange<Float>, accent: Color, steps: Int, onValue: (Float) -> Unit) {
    Slider(
        value = value.coerceIn(range.start, range.endInclusive),
        onValueChange = onValue,
        valueRange = range,
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = Surfaces.raised,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
    )
}
