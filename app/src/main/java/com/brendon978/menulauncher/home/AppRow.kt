package com.brendon978.menulauncher.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.brendon978.menulauncher.pet.petObstacle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.icons.IconRenderer

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppRow(
    entry: AppEntry,
    override: String?,
    color: Int,
    renderer: IconRenderer,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    tracksBadge: Boolean = false,
    /** Deslizar para o lado; null deixa a linha como sempre foi. */
    onSwipe: (() -> Unit)? = null,
    /** Na tela inicial: o ícone e o nome viram obstáculo do Glitch (só eles, não a linha inteira). */
    petKey: String? = null,
    modifier: Modifier = Modifier,
) {
    val tap = rememberLightTap()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .launchOrigin()
            .combinedClickable(onClick = { tap(); onClick() }, onLongClick = onLongClick)
            .then(if (onSwipe != null) Modifier.swipeToActions(onSwipe) else Modifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f, fill = false).then(if (petKey != null) Modifier.petObstacle(petKey) else Modifier),
        ) {
            AppIcon(entry, override, color, 24.dp, renderer, tracksBadge)
            Spacer(Modifier.width(14.dp))
            Text(entry.label, color = Color(color), fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
