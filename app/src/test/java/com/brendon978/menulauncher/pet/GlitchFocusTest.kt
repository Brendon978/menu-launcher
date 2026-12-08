package com.brendon978.menulauncher.pet

import com.brendon978.menulauncher.apps.AppKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GlitchFocusTest {
    private val min = 60_000L
    private val t0 = 1_800_000_000_000L
    private val liberados = setOf("com.android.dialer", "com.samsung.android.messaging")

    @Test fun comecarMarcaOFimEmEpoch() {
        val s = GlitchFocus.start(FocusState(), 25, t0)
        assertEquals(t0 + 25 * min, s.endsAt)
        assertEquals(25, s.minutes)
        assertTrue(GlitchFocus.isActive(s, t0))
        assertTrue(GlitchFocus.isActive(s, t0 + 25 * min - 1))
        assertFalse(GlitchFocus.isActive(s, t0 + 25 * min))
    }

    @Test fun semFocoTudoAbre() {
        assertTrue(GlitchFocus.canOpen(FocusState(), t0, "com.instagram.android", liberados))
    }

    @Test fun duranteOFocoSoAbreOLiberado() {
        val s = GlitchFocus.start(FocusState(), 15, t0)
        assertFalse(GlitchFocus.canOpen(s, t0 + min, "com.instagram.android", liberados))
        assertTrue(GlitchFocus.canOpen(s, t0 + min, "com.android.dialer", liberados))
        assertTrue("acabou o tempo, abre", GlitchFocus.canOpen(s, t0 + 15 * min, "com.instagram.android", liberados))
    }

    @Test fun liberadosSaoOsPadroesMaisOsMarcados() {
        val tel = AppKey("com.android.dialer", "Dialer", 0)
        val cam = AppKey("com.sec.android.app.camera", "Camera", 0)
        val marcado = AppKey("com.spotify.music", "Main", 0)
        assertEquals(
            setOf("com.android.dialer", "com.sec.android.app.camera", "com.spotify.music"),
            GlitchFocus.allowedPackages(listOf(tel, cam), setOf(marcado)),
        )
    }

    @Test fun tempoQueFaltaArredondaParaCima() {
        val s = GlitchFocus.start(FocusState(), 25, t0)
        assertEquals("25 min", GlitchFocus.remainingText(s, t0))
        assertEquals("12 min", GlitchFocus.remainingText(s, t0 + 13 * min + 1))
        assertEquals("1 min", GlitchFocus.remainingText(s, t0 + 25 * min - 5_000))
        assertEquals("0 min", GlitchFocus.remainingText(s, t0 + 26 * min))
    }

    @Test fun contadorEmMinutosESegundos() {
        val s = GlitchFocus.start(FocusState(), 50, t0)
        assertEquals("50:00", GlitchFocus.clock(s, t0))
        assertEquals("49:59", GlitchFocus.clock(s, t0 + 1_000))
        assertEquals("0:05", GlitchFocus.clock(s, t0 + 50 * min - 4_200))
        assertEquals("0:00", GlitchFocus.clock(s, t0 + 51 * min))
    }

    @Test fun terminarContaUmFocoConcluido() {
        val s = GlitchFocus.start(FocusState(completed = 2), 25, t0)
        val (antes, acabouAntes) = GlitchFocus.settle(s, t0 + 10 * min)
        assertEquals(s, antes)
        assertFalse(acabouAntes)
        val (depois, acabou) = GlitchFocus.settle(s, t0 + 25 * min)
        assertTrue(acabou)
        assertEquals(3, depois.completed)
        assertEquals(0L, depois.endsAt)
        assertFalse(GlitchFocus.isActive(depois, t0 + 25 * min))
        assertFalse("conclui uma vez só", GlitchFocus.settle(depois, t0 + 30 * min).second)
    }

    @Test fun pararNaoContaComoConcluido() {
        val s = GlitchFocus.stop(GlitchFocus.start(FocusState(completed = 1), 25, t0))
        assertEquals(0L, s.endsAt)
        assertEquals(1, s.completed)
        assertFalse(GlitchFocus.settle(s, t0 + 30 * min).second)
    }

    @Test fun furarSoContaNaoEncerra() {
        val s = GlitchFocus.breakFocus(GlitchFocus.start(FocusState(), 25, t0))
        assertEquals(1, s.broken)
        assertTrue(GlitchFocus.isActive(s, t0 + min))
    }

    @Test fun concluirSobeOVinculoUmPouco() {
        assertEquals(.53f, GlitchFocus.bondAfterDone(.5f), 1e-6f)
        assertEquals(1f, GlitchFocus.bondAfterDone(.99f), 0f)
    }

    @Test fun recadoDoBloqueioDizQuantoFalta() {
        val s = GlitchFocus.start(FocusState(), 25, t0)
        repeat(20) { i ->
            val line = GlitchFocus.blockedLine(s, t0 + 13 * min, first = false, random = Random(i))
            assertTrue(line, line.contains("12 min"))
        }
        val first = GlitchFocus.blockedLine(s, t0 + 13 * min, first = true, random = Random(1))
        assertTrue(first, first.contains("Segura o app"))
    }

    @Test fun duracoesValidas() {
        assertEquals(listOf(15, 25, 50), FOCUS_MINUTES)
        assertEquals(25, focusMinutesOrDefault(7))
        assertEquals(50, focusMinutesOrDefault(50))
    }
}
