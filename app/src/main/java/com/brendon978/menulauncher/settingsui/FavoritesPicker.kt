package com.brendon978.menulauncher.settingsui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.home.AppIcon
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.settings.FavoritesOps
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.TimeProfile
import com.brendon978.menulauncher.settings.activeFavorites
import com.brendon978.menulauncher.settings.editFavorites
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.SheetHandle
import com.brendon978.menulauncher.ui.SheetHeader
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.Type
import com.brendon978.menulauncher.ui.themed

/** Aplica o que foi marcado no seletor aos favoritos do [profile] (ou aos favoritos, sem horário). */
fun LauncherSettings.withPickedFavorites(profile: TimeProfile, picked: List<AppKey>): LauncherSettings =
    editFavorites(profile) { FavoritesOps.applySelection(it, picked) }

/**
 * Seletor de favoritos: busca e todos os apps (ícone no estilo escolhido, nome e marcador); marca e desmarca
 * vários de uma vez. "Pronto" grava; a ordem de quem já estava fica, os novos entram no fim.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesPickerSheet(
    apps: Collection<AppEntry>,
    settings: LauncherSettings,
    profile: TimeProfile,
    renderer: IconRenderer,
    strokeColor: Int,
    onApply: (List<AppKey>) -> Unit,
    onDismiss: () -> Unit,
) {
    val picked = remember { mutableStateListOf<AppKey>().apply { addAll(settings.activeFavorites(profile)) } }
    var query by remember { mutableStateOf("") }
    val sorted = remember(apps) { apps.sortedBy { it.label.lowercase() } }
    val shown = remember(sorted, query) { if (query.isBlank()) sorted else sorted.filter { fold(query.trim()) in fold(it.label) } }
    val accent = Color(strokeColor)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surfaces.card,
        shape = Shapes.sheet,
        dragHandle = { SheetHandle() },
    ) {
        Column(Modifier.fillMaxHeight(.92f).navigationBarsPadding().imePadding()) {
            SheetHeader(
                "Adicionar aos favoritos",
                subtitle = if (settings.timeProfiles) "Lista de ${profile.label.lowercase()}" else "Marque quantos quiser",
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = Space.l, vertical = Space.s)
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .background(Surfaces.raised, Shapes.m)
                    .border(1.dp, Surfaces.border, Shapes.m)
                    .padding(horizontal = Space.m),
            ) {
                Canvas(Modifier.size(16.dp)) { Pic.SEARCH.draw(this, Ink.secondary) }
                Spacer(Modifier.width(Space.s))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Buscar app", style = Type.body.themed(), color = Ink.secondary)
                    BasicTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        textStyle = Type.body.themed().copy(color = Ink.primary), cursorBrush = SolidColor(Ink.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            LazyColumn(Modifier.weight(1f)) {
                items(shown, key = { it.key.encode() }) { entry ->
                    val on = entry.key in picked
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (on) picked.remove(entry.key) else picked.add(entry.key) }
                            .padding(horizontal = Space.xl, vertical = Space.s + 2.dp),
                    ) {
                        AppIcon(entry, settings.iconOverrides[entry.key], strokeColor, 24.dp, renderer)
                        Spacer(Modifier.width(Space.m + Space.xs))
                        Text(entry.label, style = Type.body.themed(), color = Ink.primary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        CheckMark(on, accent)
                    }
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(Space.l)
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(accent, Shapes.m)
                    .clickable { onApply(picked.toList()) },
            ) {
                Text(
                    "Pronto · ${picked.size} favorito${if (picked.size == 1) "" else "s"}",
                    style = Type.body.themed().copy(fontWeight = FontWeight.SemiBold),
                    color = if (accent.luminance() > .5f) Ink.onAccent else Color.White,
                )
            }
        }
    }
}

@Composable
private fun CheckMark(on: Boolean, accent: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(24.dp)
            .background(if (on) accent else Color.Transparent, CircleShape)
            .border(1.5.dp, if (on) accent else Ink.secondary, CircleShape),
    ) {
        if (on) Canvas(Modifier.size(12.dp)) {
            val w = size.width
            val ink = if (accent.luminance() > .5f) Ink.onAccent else Color.White
            drawLine(ink, Offset(w * .12f, w * .54f), Offset(w * .4f, w * .8f), w * .16f, StrokeCap.Round)
            drawLine(ink, Offset(w * .4f, w * .8f), Offset(w * .9f, w * .2f), w * .16f, StrokeCap.Round)
        }
    }
}
