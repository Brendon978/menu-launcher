package com.brendon978.menulauncher.menu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import com.brendon978.menulauncher.ui.ActionRow
import com.brendon978.menulauncher.ui.Glyph
import com.brendon978.menulauncher.ui.SheetGroup
import com.brendon978.menulauncher.ui.SheetHandle
import com.brendon978.menulauncher.ui.SheetHeader
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces

/** Toque longo num app: opções em dois grupos, numa folha que sobe de baixo (zona do polegar). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppActionsSheet(
    label: String,
    isFavorite: Boolean,
    canUninstall: Boolean,
    onToggleFavorite: () -> Unit,
    onChangeIcon: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
    isHidden: Boolean = false,
    onRename: (() -> Unit)? = null,
    onToggleHidden: (() -> Unit)? = null,
    folderName: String? = null,
    onFolder: (() -> Unit)? = null,
    onLeaveFolder: (() -> Unit)? = null,
    /** O ícone do app no cabeçalho. */
    icon: (@Composable () -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surfaces.card,
        shape = Shapes.sheet,
        dragHandle = { SheetHandle() },
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = Space.l)) {
            SheetHeader(label, subtitle = folderName?.let { "Na pasta $it" } ?: if (isFavorite) "Nos favoritos" else null, leading = icon)
            Spacer(Modifier.height(Space.m))
            SheetGroup {
                ActionRow(if (isFavorite) "Remover dos favoritos" else "Favoritar", if (isFavorite) Glyph.STAR_OFF else Glyph.STAR) { onToggleFavorite(); onDismiss() }
                ActionRow("Trocar ícone", Glyph.IMAGE) { onChangeIcon(); onDismiss() }
                onRename?.let { r -> ActionRow("Renomear", Glyph.PENCIL) { r(); onDismiss() } }
                onToggleHidden?.let { h -> ActionRow(if (isHidden) "Mostrar na tela inicial" else "Esconder", if (isHidden) Glyph.EYE else Glyph.EYE_OFF) { h(); onDismiss() } }
                if (folderName != null) onLeaveFolder?.let { l -> ActionRow("Tirar da pasta \"$folderName\"", Glyph.FOLDER_OUT) { l(); onDismiss() } }
                else onFolder?.let { f -> ActionRow("Colocar em pasta", Glyph.FOLDER) { f(); onDismiss() } }
            }
            Spacer(Modifier.height(Space.m))
            SheetGroup {
                ActionRow("Informações do app", Glyph.INFO) { onAppInfo(); onDismiss() }
                if (canUninstall) ActionRow("Desinstalar", Glyph.TRASH, danger = true) { onUninstall(); onDismiss() }
            }
        }
    }
}

/** Caixinha para dar outro nome ao app (em branco volta ao original). */
@Composable
fun RenameDialog(original: String, current: String, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    // começa com o nome atual (ou o original), cursor no fim e teclado aberto
    val start = current.ifBlank { original }
    var value by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf(androidx.compose.ui.text.input.TextFieldValue(start, androidx.compose.ui.text.TextRange(start.length)))
    }
    val focus = androidx.compose.runtime.remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { focus.requestFocus() }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surfaces.card,
        shape = Shapes.xl,
        title = { Text("Renomear", color = Color.White) },
        text = {
            androidx.compose.material3.OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                placeholder = { Text(original) },
                supportingText = { Text("Em branco volta para \"$original\"", color = Color.White.copy(alpha = .5f)) },
                modifier = Modifier.focusRequester(focus),
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                // igual ao original conta como "sem nome próprio"
                onSave(value.text.takeIf { it.trim() != original }.orEmpty()); onDismiss()
            }) { Text("Salvar", color = Color.White) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancelar", color = Color.White.copy(alpha = .7f)) } },
    )
}

/** Escolher uma pasta existente ou criar uma nova (as pastas aparecem no modo grade). */
@Composable
fun FolderDialog(existing: List<String>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    var name by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surfaces.card,
        shape = Shapes.xl,
        title = { Text("Colocar em pasta", color = Color.White) },
        text = {
            Column {
                existing.forEach { f ->
                    Text(f, color = Color.White, fontSize = 16.sp, modifier = Modifier.fillMaxWidth().clip(Shapes.s).clickable { onPick(f); onDismiss() }.padding(vertical = Space.m, horizontal = Space.xs))
                }
                androidx.compose.material3.OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    placeholder = { Text("Nova pasta") },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(enabled = name.isNotBlank(), onClick = { onPick(name.trim()); onDismiss() }) { Text("Criar", color = Color.White) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancelar", color = Color.White.copy(alpha = .7f)) } },
    )
}
