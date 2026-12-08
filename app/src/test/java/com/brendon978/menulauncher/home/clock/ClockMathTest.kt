package com.brendon978.menulauncher.home.clock

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockMathTest {
    @Test fun textoDaHora() {
        assertEquals("08:23", ClockTime(8, 23).text)
        assertEquals("20:05", ClockTime(20, 5).text)
        assertEquals("8:23", ClockTime(20, 23, is24h = false).text)
        assertEquals("12:00", ClockTime(0, 0, is24h = false).text)
        assertEquals("12:40", ClockTime(12, 40, is24h = false).text)
    }

    @Test fun horaPorExtenso() {
        assertEquals("oito e vinte e três", timeInWords(8, 23))
        assertEquals("oito e vinte e três", timeInWords(20, 23))
        assertEquals("uma e cinco", timeInWords(13, 5))
        assertEquals("duas e um", timeInWords(2, 1))
        assertEquals("onze e cinquenta e nove", timeInWords(23, 59))
        assertEquals("dez e quinze", timeInWords(10, 15))
        assertEquals("sete e dezenove", timeInWords(7, 19))
    }

    @Test fun horaCheiaEMeia() {
        assertEquals("meia-noite", timeInWords(0, 0))
        assertEquals("meio-dia", timeInWords(12, 0))
        assertEquals("uma hora", timeInWords(1, 0))
        assertEquals("três horas", timeInWords(15, 0))
        assertEquals("oito e meia", timeInWords(8, 30))
        assertEquals("meio-dia e meia", timeInWords(12, 30))
        assertEquals("meia-noite e quarenta", timeInWords(0, 40))
    }

    @Test fun seteSegmentos() {
        // a=1 b=2 c=4 d=8 e=16 f=32 g=64
        assertEquals(0b0111111, sevenSegments(0))
        assertEquals(0b0000110, sevenSegments(1))
        assertEquals(0b1011011, sevenSegments(2))
        assertEquals(0b1001111, sevenSegments(3))
        assertEquals(0b1100110, sevenSegments(4))
        assertEquals(0b1101101, sevenSegments(5))
        assertEquals(0b1111101, sevenSegments(6))
        assertEquals(0b0000111, sevenSegments(7))
        assertEquals(0b1111111, sevenSegments(8))
        assertEquals(0b1101111, sevenSegments(9))
        assertEquals(0, sevenSegments(12))
    }

    @Test fun binarioEmColunas() {
        val cols = binaryColumns(19, 47)
        assertEquals(listOf(2, 4, 3, 4), cols.map { it.size })
        assertEquals(listOf(false, true), cols[0]) // 1
        assertEquals(listOf(true, false, false, true), cols[1]) // 9
        assertEquals(listOf(true, false, false), cols[2]) // 4
        assertEquals(listOf(false, true, true, true), cols[3]) // 7
        assertEquals(List(13) { false }, binaryColumns(0, 0).flatten())
    }

    @Test fun fracaoDoDia() {
        assertEquals(0f, dayFraction(0, 0), 0f)
        assertEquals(.5f, dayFraction(12, 0), 0f)
        assertEquals(.75f, dayFraction(18, 0), 0f)
        assertEquals(1439f / 1440f, dayFraction(23, 59), 1e-6f)
    }
}
