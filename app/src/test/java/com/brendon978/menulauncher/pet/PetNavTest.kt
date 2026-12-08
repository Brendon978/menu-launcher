package com.brendon978.menulauncher.pet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.random.Random

class PetNavTest {
    private val area = Area(0f, 0f, 400f, 800f)
    private val w = 50f
    private val h = 70f
    private val cell = 24f

    private fun grid(obstacles: List<Area>) = NavGrid.build(area, w, h, obstacles, cell)!!
    private fun me(x: Float, y: Float) = Area(x, y, x + w, y + h)

    // tela do modo uma mão com obstáculos justos: relógio e data no topo, linhas só até o fim do texto, barra de letras
    private val oneHand: List<Area> = buildList {
        add(Area(22f, 30f, 200f, 110f))   // relógio
        add(Area(22f, 115f, 160f, 135f))  // data
        add(Area(22f, 425f, 90f, 440f))   // "Favoritos"
        val widths = listOf(150f, 210f, 120f, 180f, 230f, 140f, 170f)
        widths.forEachIndexed { i, tw -> add(Area(22f, 450f + i * 42f, 22f + tw, 450f + i * 42f + 30f)) }
        add(Area(360f, 420f, 392f, 780f)) // barra de letras
    }

    // ---- grade ----

    @Test fun gradeLivreNaoEncostaEmObstaculoEAlcancaAsBordas() {
        val g = grid(oneHand)
        var free = 0
        for (c in 0 until g.size) {
            if (!g.isFree(c)) continue
            free++
            val r = me(g.x(c), g.y(c))
            assertTrue("dentro da área", r.l >= area.l && r.t >= area.t && r.r <= area.r + .01f && r.b <= area.b + .01f)
            assertTrue("fora dos obstáculos", oneHand.none { it.intersects(r) })
        }
        assertTrue("sobra bastante espaço livre", free > g.size / 3)
        // a grade chega até as bordas (ele pode beirar a tela)
        assertEquals(area.l, g.x(g.index(0, 0)), .01f)
        assertEquals(area.r - w, g.x(g.index(g.cols - 1, 0)), .01f)
        assertEquals(area.b - h, g.y(g.index(0, g.rows - 1)), .01f)
    }

    @Test fun petMaiorQueAAreaNaoTemGrade() {
        assertNull(NavGrid.build(Area(0f, 0f, 30f, 30f), w, h, emptyList(), cell))
    }

    // ---- caminho ----

    @Test fun contornaObstaculoEmVezDeDesistir() {
        // parede no meio com passagem só pela direita
        val wall = Area(0f, 380f, 300f, 420f)
        val g = grid(listOf(wall))
        val from = g.cellAt(20f, 200f)
        val to = g.cellAt(20f, 600f)
        assertFalse("linha reta está bloqueada", pathClear(g.x(from) to g.y(from), g.x(to) to g.y(to), w, h, listOf(wall)))
        val path = g.path(from, to)
        assertNotNull(path)
        val pts = path!!.map { g.x(it) to g.y(it) }
        pts.zipWithNext().forEach { (a, b) -> assertTrue(pathClear(a, b, w, h, listOf(wall))) }
        assertTrue("passou pela direita", pts.any { it.first >= 300f })
    }

    @Test fun cercadoNaoTemCaminho() {
        val wall = Area(0f, 380f, 400f, 420f)
        val g = grid(listOf(wall))
        assertNull(g.path(g.cellAt(20f, 200f), g.cellAt(20f, 600f)))
    }

    @Test fun suavizaSemZigueZagueESemAtravessar() {
        val wall = Area(0f, 380f, 300f, 420f)
        val g = grid(listOf(wall))
        val raw = g.path(g.cellAt(20f, 100f), g.cellAt(20f, 700f))!!.map { g.x(it) to g.y(it) }
        val smooth = smoothPath(raw, w, h, listOf(wall), area)
        assertEquals(raw.first(), smooth.first())
        assertEquals(raw.last(), smooth.last())
        smooth.zipWithNext().forEach { (a, b) -> assertTrue("trecho livre", pathClear(a, b, w, h, listOf(wall))) }
        // nenhuma curva fechada (zigue-zague): toda virada menor que 100°
        smooth.windowed(3).forEach { (a, b, c) ->
            val t1 = atan2(b.second - a.second, b.first - a.first)
            val t2 = atan2(c.second - b.second, c.first - b.first)
            var d = abs(t2 - t1)
            if (d > Math.PI) d = (2 * Math.PI - d).toFloat()
            assertTrue("virada de ${Math.toDegrees(d.toDouble())}°", d < Math.toRadians(100.0))
        }
        // menos esquinas que a grade (anda em diagonal em vez de escada)
        val turnsRaw = raw.windowed(3).count { (a, b, c) -> (b.first - a.first) * (c.second - b.second) != (b.second - a.second) * (c.first - b.first) }
        assertTrue(turnsRaw > 0)
        assertTrue("comprimento parecido com o da linha esticada", length(smooth) <= length(raw))
    }

    private fun length(p: List<Pair<Float, Float>>) = p.zipWithNext().sumOf { (a, b) -> hypot(b.first - a.first, b.second - a.second).toDouble() }

    // ---- destino ----

    @Test fun regressaoUmaMaoExploraATelaToda() {
        val g = grid(oneHand)
        val r = Random(11)
        val visits = IntArray(NAV_SECTORS)
        var at = g.cellAt(250f, 250f)
        val rowsHit = mutableSetOf<Int>()
        val colsHit = mutableSetOf<Int>()
        repeat(60) {
            val dest = pickDestination(g, at, r, visits, minDistance = w)
            assertTrue("sempre acha destino", dest >= 0)
            assertNotNull("e um caminho até ele", g.path(at, dest))
            val y = g.y(dest) + h / 2
            val x = g.x(dest) + w / 2
            rowsHit += (y / (area.b / 3)).toInt().coerceIn(0, 2)
            colsHit += (x / (area.r / 2)).toInt().coerceIn(0, 1)
            at = dest
        }
        assertEquals("topo, meio e rodapé", setOf(0, 1, 2), rowsHit)
        assertEquals("esquerda e direita", setOf(0, 1), colsHit)
    }

    @Test fun destinoLongeDeOndeEsta() {
        val g = grid(oneHand)
        val r = Random(4)
        val at = g.cellAt(250f, 250f)
        val dists = (0 until 40).map {
            val d = pickDestination(g, at, r, IntArray(NAV_SECTORS), minDistance = w)
            hypot(g.x(d) - g.x(at), g.y(d) - g.y(at))
        }
        assertTrue("todos a mais de minDistance", dists.all { it >= w })
        assertTrue("média vai longe (${dists.average()})", dists.average() > 180.0)
    }

    @Test fun semEspacoNaoTemDestino() {
        val g = NavGrid.build(area, w, h, listOf(area), cell)!!
        assertEquals(-1, pickDestination(g, 0, Random(1), IntArray(NAV_SECTORS), minDistance = 0f))
    }

    // ---- desempacar ----

    @Test fun emCimaDeAlgoProcuraOLivreMaisPerto() {
        val g = grid(oneHand)
        // parado em cima da segunda linha da lista
        val e = escapeFrom(g, 40f, 470f, Random(2))!!
        val r = me(g.x(e.cell), g.y(e.cell))
        assertTrue(oneHand.none { it.intersects(r) })
        assertTrue("perto (${hypot(g.x(e.cell) - 40f, g.y(e.cell) - 470f)})", hypot(g.x(e.cell) - 40f, g.y(e.cell) - 470f) < 260f)
    }

    @Test fun livreEComEspacoNaoPrecisaDesempacar() {
        assertNull(escapeFrom(grid(oneHand), 250f, 250f, Random(2)))
    }

    @Test fun cercadoPulaParaAMaiorRegiao() {
        // caixinha fechada no canto de cima: só cabe ele ali
        val box = listOf(Area(0f, 90f, 120f, 100f), Area(70f, 0f, 120f, 100f))
        val g = grid(box)
        val e = escapeFrom(g, 0f, 0f, Random(3))!!
        assertTrue("pula/voa", e.hop)
        assertTrue("fora da caixinha", g.y(e.cell) >= 100f || g.x(e.cell) >= 120f)
    }

    @Test fun empacaSemProgressoPorUmSegundoEMeio() {
        val s = StuckWatch(limitMs = 1_500, minMove = 10f)
        assertFalse(s.update(100f, 100f, 0))
        assertFalse(s.update(102f, 101f, 1_000))
        assertTrue(s.update(103f, 100f, 1_600))
        // andou: zera
        assertFalse(s.update(160f, 100f, 1_700))
        assertFalse(s.update(160f, 100f, 3_000))
        assertTrue(s.update(160f, 100f, 3_300))
    }

    // ---- bichinho ----

    @Test fun bichinhoSaiDeCimaDoBotao() {
        val out = FloatArray(2)
        val button = Area(100f, 100f, 200f, 140f)
        assertTrue(pushOut(150f, 105f, listOf(button), 6f, out))
        assertTrue("saiu por cima, o lado mais perto", out[1] <= 94f && out[0] == 150f)
        assertFalse(pushOut(10f, 10f, listOf(button), 6f, out))
        assertEquals(10f, out[0]); assertEquals(10f, out[1])
    }

    // ---- perto de um ponto e montar o trajeto ----

    @Test fun pertoDeUmPontoSoOndeDaParaChegar() {
        val wall = Area(0f, 380f, 400f, 420f) // corta a tela: embaixo não dá para chegar andando
        val g = grid(listOf(wall))
        val c = g.nearestReachable(g.cellAt(20f, 100f), 200f, 700f)
        assertTrue(c >= 0)
        assertTrue("fica do lado de cima", g.y(c) + h <= 380f)
    }

    @Test fun trajetoDeOndeEstaAteOAlvoContornando() {
        val wall = Area(0f, 380f, 300f, 420f)
        val g = grid(listOf(wall))
        val route = planRoute(g, 13f to 101f, 17f to 703f)!!
        assertEquals(13f to 101f, route.first())
        assertEquals(17f to 703f, route.last())
        route.zipWithNext().forEach { (a, b) -> assertTrue(pathClear(a, b, w, h, listOf(wall))) }
        assertNull("fechado: sem trajeto", planRoute(grid(listOf(Area(0f, 380f, 400f, 420f))), 13f to 101f, 17f to 703f))
    }

    @Test fun cacheSoRemontaQuandoATelaMuda() {
        val cache = NavCache()
        val obs = oneHand
        val a = cache.get(area, w, h, obs, cell)
        assertTrue(a === cache.get(area, w, h, obs, cell))
        assertFalse(a === cache.get(area, w, h, obs + Area(0f, 0f, 10f, 10f), cell))
    }
}
