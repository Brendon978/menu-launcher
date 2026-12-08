package com.brendon978.menulauncher.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.brendon978.menulauncher.settings.FolderOps
import com.brendon978.menulauncher.settings.GridItem
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.LetterIndex
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.IconStyle
import com.brendon978.menulauncher.ui.LocalIconStyle
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.SheetHandle
import com.brendon978.menulauncher.ui.SheetHeader
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import androidx.compose.foundation.background

/** Todos os apps em ordem alfabética; controles de música embaixo. */
@OptIn(ExperimentalFoundationApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun GridMode(
    apps: List<AppEntry>,
    settings: LauncherSettings,
    strokeColor: Int,
    renderer: IconRenderer,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    musicSlotBottom: @Composable () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = remember(apps, settings.folders) { FolderOps.gridItems(apps, settings.folders) }
    var openFolder by remember { mutableStateOf<String?>(null) }
    val color = Color(strokeColor)
    Column(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(76.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
        ) {
            items(items, key = { if (it is GridItem.App) it.entry.key.encode() else "pasta:" + it.label }) { item ->
                when (item) {
                    is GridItem.App -> GridCell(item.entry.label, color, onClick = { onLaunch(item.entry) }, onLongClick = { onAppLongPress(item.entry) }) {
                        AppIcon(item.entry, settings.iconOverrides[item.entry.key], strokeColor, 28.dp, renderer)
                    }
                    is GridItem.Folder -> GridCell(item.name, color, onClick = { openFolder = item.name }, onLongClick = { openFolder = item.name }) {
                        FolderIcon(item.apps, settings, strokeColor, renderer)
                    }
                }
            }
        }
        musicSlotBottom()
        // Na grade não há barra de letras: a busca fica fixa embaixo, na zona do polegar.
        SearchPillButton(
            color = color,
            onClick = onSearch,
            modifier = Modifier.padding(horizontal = 22.dp).padding(top = 8.dp),
        )
        Spacer(Modifier.height(8.dp))
    }

    val folder = items.filterIsInstance<GridItem.Folder>().firstOrNull { it.name == openFolder }
    if (openFolder != null && folder == null) openFolder = null
    folder?.let { f ->
        ModalBottomSheet(
            onDismissRequest = { openFolder = null },
            containerColor = Surfaces.card,
            shape = Shapes.sheet,
            dragHandle = { SheetHandle() },
        ) {
            SheetHeader(f.name, "${f.apps.size} ${if (f.apps.size == 1) "app" else "apps"}", accent = color)
            LazyVerticalGrid(
                columns = GridCells.Adaptive(76.dp),
                verticalArrangement = Arrangement.spacedBy(Space.xl),
                modifier = Modifier
                    .padding(horizontal = Space.l)
                    .padding(top = Space.s, bottom = Space.xl)
                    .navigationBarsPadding(),
            ) {
                items(f.apps, key = { it.key.encode() }) { entry ->
                    GridCell(entry.label, color, onClick = { openFolder = null; onLaunch(entry) }, onLongClick = { openFolder = null; onAppLongPress(entry) }) {
                        AppIcon(entry, settings.iconOverrides[entry.key], strokeColor, 28.dp, renderer)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GridCell(label: String, color: Color, onClick: () -> Unit, onLongClick: () -> Unit, icon: @Composable () -> Unit) {
    val tap = rememberLightTap()
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.launchOrigin().combinedClickable(onClick = { tap(); onClick() }, onLongClick = onLongClick),
    ) {
        // altura fixa para a linha de nomes ficar alinhada em qualquer estilo de ícone
        Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { icon() }
        Spacer(Modifier.height(Space.s))
        Text(label, color = color, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/** Pasta: moldura no estilo dos ícones com até 4 mini contornos dentro. */
@Composable
private fun FolderIcon(apps: List<AppEntry>, settings: LauncherSettings, strokeColor: Int, renderer: IconRenderer) {
    val style = LocalIconStyle.current
    val color = Color(strokeColor)
    val box = iconBoxSize(28.dp, style)
    val shape = RoundedCornerShape(box * .3f)
    val frame = if (style == IconStyle.OUTLINE) Modifier.border(1.4.dp, color, RoundedCornerShape(8.dp))
    // no bloco cheio os mini ícones sumiriam na cor: a pasta usa o bloco claro
    else Modifier.background(color.copy(alpha = .14f), shape).border(1.dp, color.copy(alpha = .22f), shape)
    Box(Modifier.size(if (style == IconStyle.OUTLINE) 32.dp else box).then(frame).padding(if (style == IconStyle.OUTLINE) 3.dp else 5.dp), contentAlignment = Alignment.Center) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            apps.take(4).chunked(2).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    row.forEach { AppIcon(it, settings.iconOverrides[it.key], strokeColor, 11.dp, renderer, style = IconStyle.OUTLINE) }
                }
            }
        }
    }
}
