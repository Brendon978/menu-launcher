package com.brendon978.menulauncher.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlitchMenuTest {
    @Test fun secoesNaOrdemBrincarJogosFazer() =
        assertEquals(listOf("Brincar", "Jogos", "Fazer"), playMenuSections(canTalk = true, canFocus = true).map { it.title })

    @Test fun todoJogoQueOMenuJaTinhaContinuaLa() {
        val games = playMenuSections(canTalk = false, canFocus = false).flatMap { it.actions }.mapNotNull { it.game }
        assertEquals(GameKind.entries.toSet(), games.toSet())
        assertEquals(games.size, games.toSet().size)
    }

    @Test fun bolaECocegasFicamEmBrincar() =
        assertEquals(listOf(PlayAction.BALL, PlayAction.TICKLE), playMenuSections(false, false).first { it.title == "Brincar" }.actions)

    @Test fun jogosNaOrdemCombinada() = assertEquals(
        listOf(PlayAction.MEMORY, PlayAction.FLY, PlayAction.DUEL, PlayAction.JOKENPO, PlayAction.HIDE, PlayAction.TAG, PlayAction.BUBBLES, PlayAction.BUGS),
        playMenuSections(false, false).first { it.title == "Jogos" }.actions,
    )

    @Test fun fotoSempreFocoEFalarSoQuandoDa() {
        assertEquals(listOf(PlayAction.PHOTO, PlayAction.LOOK), playMenuSections(canTalk = false, canFocus = false).last().actions)
        assertEquals(listOf(PlayAction.PHOTO, PlayAction.LOOK, PlayAction.FOCUS, PlayAction.TALK), playMenuSections(canTalk = true, canFocus = true).last().actions)
    }

    @Test fun soAsAcoesDeJogoTemJogo() {
        assertTrue(PlayAction.entries.filter { it.game == null }.toSet() == setOf(PlayAction.TICKLE, PlayAction.PHOTO, PlayAction.FOCUS, PlayAction.TALK, PlayAction.LOOK))
        assertFalse(PlayAction.BALL.game == null)
    }

    @Test fun vinculoViraFracaoDaBarra() {
        assertEquals(0f, bondFraction(-.2f), 0f)
        assertEquals(.5f, bondFraction(.5f), 0f)
        assertEquals(1f, bondFraction(1.4f), 0f)
    }
}
