package com.brendon978.menulauncher.home

/**
 * A letra sob o dedo na barra: [y] medido do topo da barra, cada letra com [itemPx] de altura.
 * Letra sem app é pulada: vale a mais próxima que tem (empate fica com a de cima). ★ sempre vale.
 */
fun letterAt(y: Float, itemPx: Float, letters: List<Char>, available: Set<Char>, star: Char = '★'): Char {
    val i = (y / itemPx).toInt().coerceIn(0, letters.lastIndex)
    fun ok(c: Char) = c == star || c in available
    if (ok(letters[i])) return letters[i]
    for (d in 1..letters.size) {
        letters.getOrNull(i - d)?.takeIf(::ok)?.let { return it }
        letters.getOrNull(i + d)?.takeIf(::ok)?.let { return it }
    }
    return letters[i]
}

/** Escala de cada letra na "onda": [distance] em letras entre o dedo e o centro dela; cresce até [peak] embaixo do dedo. */
fun waveScale(distance: Float, peak: Float = 1.9f, radius: Float = 2.6f): Float {
    val d = kotlin.math.abs(distance)
    if (d >= radius) return 1f
    // sino suave (cosseno): sem quina onde a onda termina
    return 1f + (peak - 1f) * ((kotlin.math.cos(Math.PI * d / radius).toFloat() + 1f) / 2f)
}
