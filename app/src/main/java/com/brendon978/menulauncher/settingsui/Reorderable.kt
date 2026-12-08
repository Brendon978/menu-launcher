package com.brendon978.menulauncher.settingsui

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex

/**
 * Lista curta que se reordena segurando e arrastando a linha. A ordem nova vale na tela durante o arrasto
 * e é entregue uma vez só, ao soltar ([onReorder]); linhas de altura fixa [rowHeight].
 */
@Composable
fun <T : Any> ReorderableColumn(
    items: List<T>,
    rowHeight: Dp,
    onReorder: (List<T>) -> Unit,
    modifier: Modifier = Modifier,
    row: @Composable (item: T, dragging: Boolean) -> Unit,
) {
    var local by remember { mutableStateOf(items) }
    var dragging by remember { mutableStateOf<T?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    // fora do arrasto, a lista de fora manda
    LaunchedEffect(items) { if (dragging == null) local = items }
    val rowPx = with(LocalDensity.current) { rowHeight.toPx() }
    val haptic = LocalHapticFeedback.current
    val commit by rememberUpdatedState(onReorder)
    Column(modifier.fillMaxWidth()) {
        local.forEach { item ->
            key(item) {
                val isDragging = dragging == item
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(rowHeight)
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) offset else 0f
                            if (isDragging) { scaleX = 1.02f; scaleY = 1.02f; shadowElevation = 12f }
                        }
                        .pointerInput(item) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    dragging = item
                                    offset = 0f
                                },
                                onDragEnd = {
                                    val moved = local != items
                                    dragging = null
                                    offset = 0f
                                    if (moved) commit(local)
                                },
                                onDragCancel = { dragging = null; offset = 0f; local = items },
                            ) { change, drag ->
                                change.consume()
                                offset += drag.y
                                val i = local.indexOf(item)
                                if (offset > rowPx / 2 && i < local.lastIndex) {
                                    local = local.toMutableList().apply { add(i + 1, removeAt(i)) }
                                    offset -= rowPx
                                } else if (offset < -rowPx / 2 && i > 0) {
                                    local = local.toMutableList().apply { add(i - 1, removeAt(i)) }
                                    offset += rowPx
                                }
                            }
                        },
                ) { row(item, isDragging) }
            }
        }
    }
}
