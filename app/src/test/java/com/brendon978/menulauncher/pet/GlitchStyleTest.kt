package com.brendon978.menulauncher.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** Estúdio do Glitch: visual, jeito de ser, nome e o que se desbloqueia. */
class GlitchStyleTest {
    // ---- visual ----

    @Test fun visualPadraoEhOClassicoDeHoje() {
        val l = GlitchLook()
        assertEquals(BodyShape.CLASSIC, l.body)
        assertEquals(1f, l.scale, 0f)
        assertEquals(EyeStyle.SQUARE, l.eyes)
        assertEquals(AntennaStyle.BALL, l.antenna)
        assertNull(l.outline); assertNull(l.eyeColor); assertNull(l.detail)
    }

    @Test fun visualIdaEVolta() {
        val l = GlitchLook(BodyShape.MINI, 1.25f, EyeStyle.ANIME, AntennaStyle.BOLT, 0xFF7FB7A4.toInt(), 0xFFFF5C8A.toInt(), null)
        assertEquals(l, GlitchLookCodec.decode(GlitchLookCodec.encode(l)))
    }

    @Test fun visualSemChaveOuEstranhoCaiNoPadrao() {
        assertEquals(GlitchLook(), GlitchLookCodec.decode(null))
        assertEquals(GlitchLook(), GlitchLookCodec.decode(""))
        assertEquals(GlitchLook(), GlitchLookCodec.decode("isso não é nada"))
        val l = GlitchLookCodec.decode("body=NAVE;eyes=LED;antenna=?;outline=roxo;scale=abc")
        assertEquals(BodyShape.CLASSIC, l.body)
        assertEquals(EyeStyle.LED, l.eyes)
        assertEquals(AntennaStyle.BALL, l.antenna)
        assertNull(l.outline)
        assertEquals(1f, l.scale, 0f)
    }

    @Test fun tamanhoFicaEntre08e13() {
        assertEquals(.8f, GlitchLookCodec.decode("scale=0.1").scale, 0f)
        assertEquals(1.3f, GlitchLookCodec.decode("scale=9").scale, 0f)
        assertEquals(1.3f, clampLookScale(2f), 0f)
    }

    @Test fun codigoDoVisualSoTemCaracteresSeguros() {
        val code = GlitchLookCodec.encode(GlitchLook(BodyShape.TALL, .9f, EyeStyle.VISOR, AntennaStyle.DOUBLE, 0xFF112233.toInt(), 0xFF445566.toInt(), 0xFF778899.toInt()))
        assertTrue(code, Regex("[A-Za-z0-9=;.#_]{1,200}").matches(code))
    }

    // ---- jeito de ser ----

    @Test fun jeitoIdaEVoltaEPadrao() {
        val t = GlitchTraits(chatty = .2f, naughty = 1f, energy = .75f)
        assertEquals(t, GlitchTraitsCodec.decode(GlitchTraitsCodec.encode(t)))
        assertEquals(GlitchTraits(), GlitchTraitsCodec.decode(null))
        assertEquals(GlitchTraits(chatty = 1f), GlitchTraitsCodec.decode("chatty=7;naughty=x"))
    }

    @Test fun padraoDoJeitoNaoMudaNada() {
        assertEquals(1f, traitScale(GlitchTraits().chatty), 0f)
        assertEquals(1f, traitScale(GlitchTraits().naughty), 0f)
        assertEquals(1f, traitPace(GlitchTraits().energy), 0f)
    }

    @Test fun falanteMudaOIntervaloDasFalas() {
        repeat(50) {
            assertEquals(nextIdleGapMs(Random(it)), nextIdleGapMs(Random(it), chatty = .5f))
            assertTrue(nextIdleGapMs(Random(it), chatty = 1f) < nextIdleGapMs(Random(it), chatty = .5f))
            assertTrue(nextIdleGapMs(Random(it), chatty = 0f) > nextIdleGapMs(Random(it), chatty = .5f))
        }
    }

    @Test fun caladoNaoComentaEFalanteComentaMais() {
        val longe = 20 * 60_000L
        assertFalse((0 until 500).any { commentNow(0L, longe, Random(it), chatty = 0f) })
        val normal = (0 until 1_000).count { commentNow(0L, longe, Random(it)) }
        val falante = (0 until 1_000).count { commentNow(0L, longe, Random(it), chatty = 1f) }
        assertTrue("$falante > $normal", falante > normal + 200)
    }

    private val entediado = Drives(energy = .45f, boredom = .75f, longing = .2f, curiosity = .2f)

    @Test fun semTravessuraNaoApronta() {
        assertFalse((0 until 400).any { decide(entediado, .5f, false, Random(it), naughty = 0f) == Activity.PRANK })
    }

    @Test fun travessoAprontaMais() {
        val normal = (0 until 400).count { decide(entediado, .5f, false, Random(it)) == Activity.PRANK }
        val travesso = (0 until 400).count { decide(entediado, .5f, false, Random(it), naughty = 1f) == Activity.PRANK }
        assertEquals(normal, (0 until 400).count { decide(entediado, .5f, false, Random(it), naughty = .5f) == Activity.PRANK })
        assertTrue("$travesso > $normal", travesso > normal)
        assertEquals(.5f, mischiefChance(.5f), 0f)
        assertEquals(0f, mischiefChance(0f), 0f)
        assertTrue(mischiefChance(1f) > .5f)
    }

    @Test fun energiaMudaORitmoDasVontades() {
        val calm = Drives()
        val normal = tick(calm, 300f, TickCtx())
        assertEquals(normal, tick(calm, 300f, TickCtx(), energy = .5f))
        val agitado = tick(calm, 300f, TickCtx(), energy = 1f)
        val calmo = tick(calm, 300f, TickCtx(), energy = 0f)
        assertTrue(agitado.boredom > normal.boredom && normal.boredom > calmo.boredom)
        assertTrue("agitado cansa menos", agitado.energy > normal.energy)
        assertTrue(decisionGapMs(Random(1), 1f) < decisionGapMs(Random(1), .5f))
        assertEquals(Random(3).nextLong(7_000, 13_000), decisionGapMs(Random(3), .5f))
    }

    // ---- nome ----

    @Test fun nomePadraoELimpo() {
        assertEquals("Glitch", glitchName(""))
        assertEquals("Glitch", glitchName("   "))
        assertEquals("Bit", glitchName("  Bit "))
        assertEquals(VISIT_NAME_MAX, glitchName("Um nome comprido demais para caber").length)
        assertEquals("Bi", glitchName("B\u0000i"))
    }

    @Test fun nomeDasVisitasVemDoEstudio() {
        assertEquals("Bit", visitName("Bit", "Glitch"))
        assertEquals("Bit", visitName("Bit", "Antigo"))
        // quem já tinha dado nome nas visitas e não mexeu no estúdio continua com ele
        assertEquals("Antigo", visitName("Glitch", "Antigo"))
        assertEquals("Glitch", visitName("Glitch", ""))
    }

    // ---- conquistas ----

    @Test fun acessoriosNovosEscolhiveis() {
        listOf(Accessory.GLASSES, Accessory.BEANIE, Accessory.CAPE, Accessory.CROWN).forEach { assertTrue(it.choosable) }
        // os que já existiam não ganham cópia
        assertEquals(1, Accessory.entries.count { it.label == "Boné" })
        assertEquals(1, Accessory.entries.count { it.label == "Fone" })
        assertEquals(1, Accessory.entries.count { it.label == "Cachecol" })
    }

    @Test fun antigosSempreLiberados() {
        val zero = GlitchProgress()
        listOf(Accessory.NONE, Accessory.CAP, Accessory.SUNGLASSES, Accessory.HEADPHONES, Accessory.HELMET, Accessory.SCARF, Accessory.BOWTIE)
            .forEach { assertTrue(it.name, isUnlocked(it, zero)); assertNull(lockText(it)) }
    }

    @Test fun capaPedeCincoFocos() {
        assertFalse(isUnlocked(Accessory.CAPE, GlitchProgress(focusDone = 4)))
        assertTrue(isUnlocked(Accessory.CAPE, GlitchProgress(focusDone = 5)))
        assertEquals("Conclua 5 focos", lockText(Accessory.CAPE))
    }

    @Test fun coroaPedeVinculo() {
        assertFalse(isUnlocked(Accessory.CROWN, GlitchProgress(bond = .84f)))
        assertTrue(isUnlocked(Accessory.CROWN, GlitchProgress(bond = .85f)))
        assertEquals("Chegue a 85% de vínculo", lockText(Accessory.CROWN))
    }

    @Test fun recordesDosJogosDesbloqueiam() {
        assertFalse(isUnlocked(Accessory.GLASSES, GlitchProgress(memoryBest = 5)))
        assertTrue(isUnlocked(Accessory.GLASSES, GlitchProgress(memoryBest = 6)))
        assertFalse(isUnlocked(Accessory.BEANIE, GlitchProgress(flyBest = 9)))
        assertTrue(isUnlocked(Accessory.BEANIE, GlitchProgress(flyBest = 10)))
        assertEquals("Faça 6 na Memória", lockText(Accessory.GLASSES))
        assertEquals("Passe 10 muros no Voo", lockText(Accessory.BEANIE))
    }

    @Test fun progressoDoCadeado() {
        assertEquals("3 de 5", unlockProgress(Accessory.CAPE, GlitchProgress(focusDone = 3)))
        assertEquals("60 de 85%", unlockProgress(Accessory.CROWN, GlitchProgress(bond = .6f)))
        assertNull(unlockProgress(Accessory.CAP, GlitchProgress()))
    }
}
