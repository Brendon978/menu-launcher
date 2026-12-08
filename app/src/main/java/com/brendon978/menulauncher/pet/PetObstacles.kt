package com.brendon978.menulauncher.pet

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned

/**
 * O que está na tela inicial (posições na janela). [rects]: o que se toca ou se lê e o robozinho não pode
 * cobrir, registrado justo (a linha só até o fim do texto, o relógio só no tamanho dele). [areas]: blocos
 * com nome (a lista, o topo) que ele usa de referência, para sentar em cima, mas pode atravessar.
 */
class PetObstacles {
    val rects: SnapshotStateMap<String, Rect> = mutableStateMapOf()
    val areas: SnapshotStateMap<String, Rect> = mutableStateMapOf()

    /** Tudo com nome: os blocos e os obstáculos (o obstáculo vence se o nome repetir). */
    fun named(): Map<String, Rect> = areas + rects
}

val LocalPetObstacles = compositionLocalOf<PetObstacles?> { null }

/** Marca este elemento como obstáculo para o robozinho; some do mapa quando o elemento sai da tela. */
fun Modifier.petObstacle(key: String): Modifier = composed {
    val reg = LocalPetObstacles.current ?: return@composed this
    DisposableEffect(key) { onDispose { reg.rects.remove(key) } }
    onGloballyPositioned { put(reg.rects, key, it.boundsInRoot()) }
}

/** Marca um bloco com nome (referência para ele sentar em cima) sem impedir que ele passe por ali. */
fun Modifier.petArea(key: String): Modifier = composed {
    val reg = LocalPetObstacles.current ?: return@composed this
    DisposableEffect(key) { onDispose { reg.areas.remove(key) } }
    onGloballyPositioned { put(reg.areas, key, it.boundsInRoot()) }
}

// recortado para fora (linha rolada para fora da lista) ou vazio (espaço de música sem música): não conta
private fun put(map: SnapshotStateMap<String, Rect>, key: String, r: Rect) {
    if (r.width < 1f || r.height < 1f) map.remove(key) else if (map[key] != r) map[key] = r
}
