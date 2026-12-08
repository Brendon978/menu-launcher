package com.brendon978.menulauncher.settingsui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.brendon978.menulauncher.home.clock.ClockTime
import com.brendon978.menulauncher.settings.HomeMode
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.Preset
import com.brendon978.menulauncher.settings.StrokeAuto
import com.brendon978.menulauncher.settings.clockAxes
import com.brendon978.menulauncher.settings.effectiveClock
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.Type
import com.brendon978.menulauncher.ui.themed
import kotlinx.coroutines.delay

private val PREVIEW_HEIGHT = 132.dp

/**
 * Estilo: tudo por miniatura. A prévia da tela inicial gruda no topo enquanto a página rola,
 * para ver cada troca na hora.
 */
@Composable
internal fun StylePage(
    settings: LauncherSettings,
    color: Color,
    target: String?,
    onBack: () -> Unit,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onPreset: (Preset) -> Unit,
) {
    val scroll = rememberScrollState()
    var headerPx by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        AnchoredColumn(
            scroll, target,
            Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = Space.l).padding(bottom = 96.dp),
        ) {
            Box(Modifier.onSizeChanged { headerPx = it.height }) { PageHeader(SettingsPage.STYLE.title, onBack) }
            // lugar da prévia: ela é desenhada por cima e para no topo
            Spacer(Modifier.height(PREVIEW_HEIGHT + Space.s))

            Section("presets", "Temas prontos") { PresetRow(settings, onPreset) }
            Section("layout", "Layout") { LayoutPicker(settings, color, onChange) }
            Section("clock", "Relógio") {
                ClockPicker(settings, color, onChange, time = rememberTickingPreviewTime(), animate = true)
            }
            if (clockAxes(settings.mode).any) {
                Section("clockPosition", "Posição do relógio") { ClockPositionPicker(settings, color, onChange) }
            }
            Section("clockFont", "Fonte do relógio") { ClockFontPicker(settings, color, onChange) }
            Section("appFont", "Fonte do app") { AppFontPicker(settings, color, onChange) }
            Section("iconStyle", "Ícones dos apps") { IconStylePicker(settings, color, onChange) }
            Section("strokeColor", "Cor do traço") { StrokeColorPicker(settings, onChange) }
            Section("strokeAuto", "Cor automática") { StrokeAutoPicker(settings, onChange) }
            if (settings.mode == HomeMode.PANEL) {
                Section("panel", "Painel") { PanelOptions(settings, onChange) }
            }
            SettingsGroup("Barra de letras") {
                SwitchItem("alphabetAutoHide", Pic.LETTERS, SettingsPage.STYLE.tint, color, settings.alphabetAutoHide) { v ->
                    onChange { it.copy(alphabetAutoHide = v) }
                }
            }
        }
        // a prévia acompanha a página até encostar no topo e fica ali
        val y = (headerPx - scroll.value).coerceAtLeast(0)
        Column(
            Modifier
                .offset { IntOffset(0, y) }
                .fillMaxWidth()
                .background(Surfaces.background)
                .padding(horizontal = Space.l)
                .padding(top = if (y == 0) Space.s else 0.dp, bottom = Space.s),
        ) {
            HomeLivePreview(
                settings, color, height = PREVIEW_HEIGHT,
                tag = listOfNotNull(settings.mode.label, settings.effectiveClock().label, settings.clockFont?.label).joinToString(" · "),
            )
        }
    }
}

/** Seção do Estilo: título pequeno e o seletor; a busca rola até ela pelo [id]. */
@Composable
private fun Section(id: String, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().settingAnchor(id)) {
        GroupTitle(title)
        content()
    }
}

/** Hora das prévias de relógio que anda um minuto a cada 2,5 s: cada estilo mostra a própria troca. */
@Composable
private fun rememberTickingPreviewTime(): ClockTime {
    val t by produceState(PREVIEW_TIME) {
        var minutes = PREVIEW_TIME.hour * 60 + PREVIEW_TIME.minute
        while (true) {
            delay(2_500)
            minutes = (minutes + 1) % 1440
            value = ClockTime(minutes / 60, minutes % 60)
        }
    }
    return t
}

/** Bolinhas de cor e o campo de hex. */
@Composable
private fun StrokeColorPicker(settings: LauncherSettings, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    ColorRow(settings.strokeColor) { c -> onChange { it.copy(strokeColor = c) } }
    var hex by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        value = hex,
        onValueChange = { v ->
            hex = v
            parseHexColor(v)?.let { c -> onChange { it.copy(strokeColor = c) } }
        },
        singleLine = true,
        placeholder = { Text("ou digite um hex, ex.: #A0C4FF") },
        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
    )
}

/** Desligada, por horário (com as cores de dia e de noite) ou pelo papel de parede. */
@Composable
private fun StrokeAutoPicker(settings: LauncherSettings, onChange: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StrokeAuto.entries.forEach { m ->
            Chip(m.label, settings.strokeAuto == m) { onChange { it.copy(strokeAuto = m) } }
        }
    }
    if (settings.strokeAuto == StrokeAuto.BY_TIME) {
        Text("Dia (7h às 19h)", style = Type.caption.themed(), color = Ink.secondary, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
        ColorRow(settings.strokeDay) { c -> onChange { it.copy(strokeDay = c) } }
        Text("Noite", style = Type.caption.themed(), color = Ink.secondary, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
        ColorRow(settings.strokeNight) { c -> onChange { it.copy(strokeNight = c) } }
    }
    if (settings.strokeAuto == StrokeAuto.BY_WALLPAPER) {
        Text(
            "Usa a cor principal do papel de parede, clareada para dar contraste. Se ele não informar cor, vale a cor escolhida acima.",
            style = Type.caption.themed(), color = Ink.secondary,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
internal fun ColorRow(selected: Int, onPick: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        COLOR_CHOICES.forEach { c ->
            Box(
                Modifier
                    .size(36.dp)
                    .background(Color(c), CircleShape)
                    .border(if (c == selected) 3.dp else 1.dp, Color.White.copy(alpha = if (c == selected) 1f else 0.3f), CircleShape)
                    .clickable { onPick(c) },
            )
        }
    }
}
