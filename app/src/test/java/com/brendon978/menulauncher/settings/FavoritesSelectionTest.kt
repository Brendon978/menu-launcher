package com.brendon978.menulauncher.settings

import com.brendon978.menulauncher.apps.AppKey
import org.junit.Assert.assertEquals
import org.junit.Test

/** Seletor de vários apps de uma vez: a ordem que você já arrumou fica, os novos entram no fim. */
class FavoritesSelectionTest {
    private val a = AppKey("a", "A", 0L)
    private val b = AppKey("b", "B", 0L)
    private val c = AppKey("c", "C", 0L)
    private val d = AppKey("d", "D", 0L)

    @Test fun mantemAOrdemAtualETiraOsDesmarcados() {
        assertEquals(listOf(c, a), FavoritesOps.applySelection(listOf(c, b, a), listOf(a, c)))
    }

    @Test fun novosEntramNoFimNaOrdemEmQueForamMarcados() {
        assertEquals(listOf(b, d, a), FavoritesOps.applySelection(listOf(b), listOf(d, b, a)))
    }

    @Test fun nadaMarcadoEsvazia() {
        assertEquals(emptyList<AppKey>(), FavoritesOps.applySelection(listOf(a, b), emptyList()))
    }

    @Test fun marcadoRepetidoEntraUmaVez() {
        assertEquals(listOf(a, c), FavoritesOps.applySelection(listOf(a), listOf(c, a, c)))
    }
}
