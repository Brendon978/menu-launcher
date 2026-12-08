package com.brendon978.menulauncher.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ScreenTimeNagTest {
    @Test fun abaixoDeDuasHorasNaoComenta() {
        assertNull(screenTimeLimitToComment(119, emptySet()))
    }

    @Test fun passouDeUmLimiteComenta() {
        assertEquals(2, screenTimeLimitToComment(120, emptySet()))
        assertEquals(4, screenTimeLimitToComment(4 * 60 + 5, setOf(2)))
        assertEquals(6, screenTimeLimitToComment(7 * 60, setOf(2, 4)))
    }

    @Test fun limiteJaComentadoNaoRepete() {
        assertNull(screenTimeLimitToComment(3 * 60, setOf(2)))
        assertNull(screenTimeLimitToComment(9 * 60, setOf(2, 4, 6)))
    }

    @Test fun pulandoLimitesComentaSoOMaior() {
        assertEquals(6, screenTimeLimitToComment(6 * 60 + 1, emptySet()))
        val n = ScreenNag(day = 20261208).mark(6)
        assertEquals(setOf(2, 4, 6), n.commented)
    }

    @Test fun diaNovoZeraOsComentados() {
        val ontem = ScreenNag(day = 20261207, commented = setOf(2, 4))
        assertEquals(ScreenNag(day = 20261208), ontem.forDay(20261208))
        assertEquals(ontem, ontem.forDay(20261207))
    }

    @Test fun frasesVariadasPorLimite() {
        listOf(2, 4, 6).forEach { h ->
            val frases = (0 until 40).map { screenTimeLine(h, Random(it)) }.toSet()
            assertTrue("varia no limite $h", frases.size >= 3)
            assertTrue(frases.all { it.isNotBlank() && it.length <= 80 })
        }
    }
}
