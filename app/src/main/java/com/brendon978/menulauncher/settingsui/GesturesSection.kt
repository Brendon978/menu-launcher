package com.brendon978.menulauncher.settingsui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.settings.GestureAction
import com.brendon978.menulauncher.settings.GestureChoice
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.doubleTapChoice
import com.brendon978.menulauncher.settings.withDoubleTap
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.SheetGroup
import com.brendon978.menulauncher.ui.SheetHandle
import com.brendon978.menulauncher.ui.SheetHeader
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.Type
import com.brendon978.menulauncher.ui.themed

/** Gestos e atalhos: os três gestos do fundo, deslizar um app e a IA conectada. */
@Composable
fun GesturesPage(
    settings: LauncherSettings,
    apps: Map<AppKey, AppEntry>,
    accent: Color,
    onChange: ((LauncherSettings) -> LauncherSettings) -> Unit,
    aiSection: @Composable () -> Unit,
) {
    val tint = SettingsPage.GESTURES.tint
    SettingsGroup("No fundo da tela") {
        GestureRow("gestureDown", Pic.ARROW_DOWN, tint, settings.gestureDown, apps) { c -> onChange { it.copy(gestureDown = c) } }
        RowDivider()
        GestureRow("gestureUp", Pic.ARROW_UP, tint, settings.gestureUp, apps) { c -> onChange { it.copy(gestureUp = c) } }
        RowDivider()
        GestureRow("gestureDoubleTap", Pic.DOUBLE_TAP, tint, settings.doubleTapChoice(), apps) { c -> onChange { it.withDoubleTap(c) } }
    }
    SettingsGroup("Nos apps") {
        SwitchItem("swipeAppActions", Pic.SWIPE_SIDE, tint, accent, settings.swipeAppActions) { v -> onChange { it.copy(swipeAppActions = v) } }
    }
    SettingsGroup("IA") {
        GroupBlock(id = "ai") { aiSection() }
    }
}

private fun GestureChoice.label(apps: Map<AppKey, AppEntry>): String =
    if (action == GestureAction.APP) app?.let { apps[it]?.label ?: it.packageName } ?: action.label else action.label

/** Uma linha por gesto, com a ação de agora à direita; tocar abre a folha com as opções. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GestureRow(id: String, pic: Pic, tint: Color, choice: GestureChoice, apps: Map<AppKey, AppEntry>, onPick: (GestureChoice) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    var pickingApp by remember { mutableStateOf(false) }
    NavItem(id, pic, tint, value = choice.label(apps)) { choosing = true }
    if (choosing) {
        ModalBottomSheet(
            onDismissRequest = { choosing = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = Surfaces.card,
            shape = Shapes.sheet,
            dragHandle = { SheetHandle() },
        ) {
            Column(Modifier.navigationBarsPadding().padding(bottom = Space.l)) {
                SheetHeader(SettingsCatalog[id].title, subtitle = "O que esse gesto faz")
                Spacer(Modifier.height(Space.m))
                SheetGroup {
                    GestureAction.entries.forEach { a ->
                        val text = if (a == GestureAction.APP && choice.action == a) choice.label(apps) else a.label
                        OptionLine(text, selected = choice.action == a, note = if (a == GestureAction.LOCK) com.brendon978.menulauncher.system.LOCK_WARNING else null) {
                            choosing = false
                            if (a == GestureAction.APP) pickingApp = true else onPick(GestureChoice(a))
                        }
                    }
                }
            }
        }
    }
    if (pickingApp) AppPickerSheet(apps.values, onDismiss = { pickingApp = false }) { entry ->
        pickingApp = false
        onPick(GestureChoice(GestureAction.APP, entry.key))
    }
}

/** Linha de escolha numa folha: texto e um visto quando é a escolhida. */
@Composable
internal fun OptionLine(text: String, selected: Boolean, note: String? = null, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = Space.l),
    ) {
        Column(Modifier.weight(1f).padding(vertical = if (note != null) 8.dp else 0.dp)) {
            Text(text, style = Type.body.themed(), color = Ink.primary)
            note?.let { Text(it, style = Type.caption.themed(), color = Color(0xFFFFD166)) }
        }
        if (selected) Canvas(Modifier.size(18.dp)) {
            val w = size.width
            drawLine(Ink.primary, Offset(w * .16f, w * .52f), Offset(w * .4f, w * .76f), w * .12f, StrokeCap.Round)
            drawLine(Ink.primary, Offset(w * .4f, w * .76f), Offset(w * .86f, w * .26f), w * .12f, StrokeCap.Round)
        }
    }
}

/** Folha com todos os apps em ordem alfabética. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppPickerSheet(apps: Collection<AppEntry>, title: String = "Escolha o app", onDismiss: () -> Unit, onPick: (AppEntry) -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surfaces.card,
        shape = Shapes.sheet,
        dragHandle = { SheetHandle() },
    ) {
        SheetHeader(title)
        val sorted = remember(apps) { apps.sortedBy { it.label.lowercase() } }
        LazyColumn(Modifier.navigationBarsPadding().padding(bottom = 12.dp)) {
            items(sorted, key = { it.key.encode() }) { entry ->
                Text(
                    entry.label,
                    style = Type.body.themed(),
                    color = Ink.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPick(entry) }
                        .padding(horizontal = 24.dp, vertical = 14.dp),
                )
            }
        }
    }
}
