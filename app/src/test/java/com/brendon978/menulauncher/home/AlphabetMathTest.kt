package com.brendon978.menulauncher.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlphabetMathTest {
    private val bar = listOf('★') + ('A'..'Z') + '#'
    private val all = bar.toSet()

    @Test fun letraSobODedo() {
        assertEquals('★', letterAt(5f, 20f, bar, all))
        assertEquals('A', letterAt(25f, 20f, bar, all))
        assertEquals('C', letterAt(3 * 20f + 19f, 20f, bar, all))
        // fora da barra fica na ponta
        assertEquals('★', letterAt(-40f, 20f, bar, all))
        assertEquals('#', letterAt(9999f, 20f, bar, all))
    }

    @Test fun letraSemAppEPulada() {
        val tem = setOf('A', 'E', 'M')
        // C fica entre A (2 letras acima) e E (2 abaixo): empate vai para cima
        assertEquals('A', letterAt(3 * 20f + 10f, 20f, bar, tem))
        assertEquals('E', letterAt(4 * 20f + 10f, 20f, bar, tem))
        assertEquals('M', letterAt(9999f, 20f, bar, tem))
        // ★ vale sempre, mesmo sem nada
        assertEquals('★', letterAt(0f, 20f, bar, emptySet()))
        assertEquals('★', letterAt(500f, 20f, bar, emptySet()))
    }

    @Test fun ondaCresceSobODedoEDiminuiComADistancia() {
        assertEquals(1.9f, waveScale(0f), 1e-4f)
        assertEquals(1f, waveScale(2.6f), 1e-4f)
        assertEquals(1f, waveScale(10f), 0f)
        val perto = waveScale(1f)
        assertTrue(perto > 1f && perto < 1.9f)
        assertTrue(waveScale(.5f) > waveScale(1f))
        assertEquals(waveScale(1f), waveScale(-1f), 0f)
    }
}
