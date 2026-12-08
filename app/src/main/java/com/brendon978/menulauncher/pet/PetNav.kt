package com.brendon978.menulauncher.pet

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

// ---- andar com liberdade: grade grossa sobre o espaço livre, busca de caminho e desempacar ----
// Tudo aqui roda só quando ele escolhe para onde ir (nunca por quadro).

/** Regiões (3×3) da tela para lembrar por onde ele já andou e preferir as outras. */
const val NAV_SECTORS = 9

/** Região conectada com menos células que isto = ele está cercado (pula ou voa para sair). */
private const val CORNERED_CELLS = 6

/**
 * Grade dos lugares onde o robô (canto superior esquerdo, tamanho [w]×[h]) cabe sem encostar em nada.
 * Os pontos vão de borda a borda da área (a primeira coluna encosta na esquerda, a última na direita),
 * com passo nunca maior que a célula pedida: andar de um ponto livre ao vizinho também é livre.
 */
class NavGrid private constructor(
    val area: Area,
    val w: Float,
    val h: Float,
    /** Os obstáculos com que foi montada (para conferir se um lugar qualquer está livre). */
    val obstacles: List<Area>,
    val cols: Int,
    val rows: Int,
    private val xs: FloatArray,
    private val ys: FloatArray,
    private val free: BooleanArray,
) {
    val size get() = cols * rows
    fun index(i: Int, j: Int) = j * cols + i
    fun col(c: Int) = c % cols
    fun row(c: Int) = c / cols
    fun x(c: Int) = xs[c % cols]
    fun y(c: Int) = ys[c / cols]
    fun isFree(c: Int) = c in 0 until size && free[c]

    /** A célula mais perto de (x, y) (canto superior esquerdo do robô), livre ou não. */
    fun cellAt(x: Float, y: Float): Int = index(nearest(xs, x), nearest(ys, y))

    private fun nearest(a: FloatArray, v: Float): Int {
        if (a.size == 1) return 0
        val step = (a.last() - a.first()) / (a.size - 1)
        return ((v - a.first()) / step).let { kotlin.math.round(it).toInt() }.coerceIn(0, a.size - 1)
    }

    private fun neighbors(c: Int, out: IntArray): Int {
        val i = col(c)
        val j = row(c)
        var n = 0
        for (dj in -1..1) for (di in -1..1) {
            if (di == 0 && dj == 0) continue
            val ni = i + di
            val nj = j + dj
            if (ni !in 0 until cols || nj !in 0 until rows) continue
            val nc = index(ni, nj)
            if (!free[nc]) continue
            // diagonal só com os dois lados livres: não corta a quina de nada
            if (di != 0 && dj != 0 && (!free[index(ni, j)] || !free[index(i, nj)])) continue
            out[n++] = nc
        }
        return n
    }

    private fun dist(a: Int, b: Int) = hypot(x(a) - x(b), y(a) - y(b))

    /** A* em 8 direções; null quando não há caminho. Inclui as duas pontas. */
    fun path(from: Int, to: Int): IntArray? {
        if (!isFree(from) || !isFree(to)) return null
        if (from == to) return intArrayOf(from)
        val g = FloatArray(size) { Float.POSITIVE_INFINITY }
        val f = FloatArray(size) { Float.POSITIVE_INFINITY }
        val came = IntArray(size) { -1 }
        val closed = BooleanArray(size)
        val open = BooleanArray(size)
        val nb = IntArray(8)
        g[from] = 0f
        f[from] = dist(from, to)
        open[from] = true
        var openCount = 1
        while (openCount > 0) {
            // grade pequena (poucas centenas de células): busca linear do menor f basta
            var cur = -1
            var best = Float.POSITIVE_INFINITY
            for (c in 0 until size) if (open[c] && f[c] < best) { best = f[c]; cur = c }
            if (cur == to) break
            open[cur] = false; openCount--
            closed[cur] = true
            val n = neighbors(cur, nb)
            for (k in 0 until n) {
                val nc = nb[k]
                if (closed[nc]) continue
                val ng = g[cur] + dist(cur, nc)
                if (ng < g[nc]) {
                    g[nc] = ng
                    f[nc] = ng + dist(nc, to)
                    came[nc] = cur
                    if (!open[nc]) { open[nc] = true; openCount++ }
                }
            }
        }
        if (came[to] < 0) return null
        val out = ArrayList<Int>()
        var c = to
        while (c != -1) { out += c; c = came[c] }
        return out.asReversed().toIntArray()
    }

    /** Rótulo da região conectada de cada célula livre (-1 = ocupada) e o tamanho de cada região. */
    fun regions(): Pair<IntArray, IntArray> {
        val label = IntArray(size) { -1 }
        val sizes = ArrayList<Int>()
        val queue = IntArray(size)
        val nb = IntArray(8)
        for (s in 0 until size) {
            if (!free[s] || label[s] >= 0) continue
            val id = sizes.size
            var head = 0
            var tail = 0
            queue[tail++] = s
            label[s] = id
            while (head < tail) {
                val c = queue[head++]
                val n = neighbors(c, nb)
                for (k in 0 until n) if (label[nb[k]] < 0) { label[nb[k]] = id; queue[tail++] = nb[k] }
            }
            sizes += tail
        }
        return label to sizes.toIntArray()
    }

    /** A célula livre mais perto de (x, y) em linha reta; -1 se não houver nenhuma. */
    fun nearestFree(x: Float, y: Float, region: Int = -1, labels: IntArray? = null): Int {
        var best = -1
        var bd = Float.POSITIVE_INFINITY
        for (c in 0 until size) {
            if (!free[c]) continue
            if (region >= 0 && labels != null && labels[c] != region) continue
            val d = hypot(xs[c % cols] - x, ys[c / cols] - y)
            if (d < bd) { bd = d; best = c }
        }
        return best
    }

    companion object {
        /** null quando o robô nem cabe na área. */
        fun build(area: Area, w: Float, h: Float, obstacles: List<Area>, cell: Float): NavGrid? {
            val maxX = area.r - w
            val maxY = area.b - h
            if (maxX < area.l || maxY < area.t || cell <= 0f) return null
            val xs = spread(area.l, maxX, cell)
            val ys = spread(area.t, maxY, cell)
            val free = BooleanArray(xs.size * ys.size)
            for (j in ys.indices) for (i in xs.indices) {
                val l = xs[i]; val t = ys[j]; val r = l + w; val b = t + h
                var ok = true
                for (k in obstacles.indices) {
                    val o = obstacles[k]
                    if (l < o.r && o.l < r && t < o.b && o.t < b) { ok = false; break }
                }
                free[j * xs.size + i] = ok
            }
            return NavGrid(area, w, h, obstacles, xs.size, ys.size, xs, ys, free)
        }

        private fun spread(from: Float, to: Float, cell: Float): FloatArray {
            val span = to - from
            if (span <= 0f) return floatArrayOf(from)
            val n = ceil(span / cell).toInt() + 1
            return FloatArray(n) { from + span * it / (n - 1) }
        }
    }
}

/**
 * Do caminho em escada da grade para um caminho de andar: estica (pula os pontos que a linha reta dispensa)
 * e arredonda as esquinas (corte de Chaikin), sempre conferindo que cada trecho continua livre.
 */
fun smoothPath(points: List<Pair<Float, Float>>, w: Float, h: Float, obstacles: List<Area>, area: Area): List<Pair<Float, Float>> {
    if (points.size <= 2) return points
    // 1. esticar
    val pulled = ArrayList<Pair<Float, Float>>()
    pulled += points.first()
    var i = 0
    while (i < points.lastIndex) {
        // avança enquanto a linha reta continua livre (uma conferência por ponto, não todas contra todas)
        var j = i + 1
        while (j < points.lastIndex && pathClear(points[i], points[j + 1], w, h, obstacles)) j++
        pulled += points[j]
        i = j
    }
    // 2. arredondar as esquinas que sobraram, só onde o atalho também é livre
    var cur: List<Pair<Float, Float>> = pulled
    repeat(2) {
        if (cur.size <= 2) return cur
        val next = ArrayList<Pair<Float, Float>>()
        next += cur.first()
        for (k in 1 until cur.lastIndex) {
            val p = cur[k]
            val a = lerp(p, cur[k - 1], .25f)
            val b = lerp(p, cur[k + 1], .25f)
            if (inside(a, area, w, h) && inside(b, area, w, h) && pathClear(a, b, w, h, obstacles)) { next += a; next += b } else next += p
        }
        next += cur.last()
        cur = next
    }
    return cur
}

private fun lerp(a: Pair<Float, Float>, b: Pair<Float, Float>, k: Float) = (a.first + (b.first - a.first) * k) to (a.second + (b.second - a.second) * k)
private fun inside(p: Pair<Float, Float>, a: Area, w: Float, h: Float) = p.first >= a.l - .5f && p.second >= a.t - .5f && p.first + w <= a.r + .5f && p.second + h <= a.b + .5f

/** Em qual das [NAV_SECTORS] regiões (3×3) fica a célula. */
fun NavGrid.sector(c: Int): Int {
    val sx = ((x(c) + w / 2 - area.l) / (area.r - area.l) * 3).toInt().coerceIn(0, 2)
    val sy = ((y(c) + h / 2 - area.t) / (area.b - area.t) * 3).toInt().coerceIn(0, 2)
    return sy * 3 + sx
}

/**
 * Para onde ir agora: um lugar alcançável a partir de [from], a pelo menos [minDistance], sorteado com peso.
 * Pesa mais o que está longe, as regiões por onde ele andou pouco ([visits], atualizado aqui) e um pouco
 * as beiradas da tela (gosta de beirar). -1 quando não há nenhum.
 */
fun pickDestination(grid: NavGrid, from: Int, random: Random, visits: IntArray, minDistance: Float): Int {
    if (!grid.isFree(from)) return -1
    val (labels, _) = grid.regions()
    val region = labels[from]
    val diag = hypot(grid.area.r - grid.area.l, grid.area.b - grid.area.t)
    val cand = IntArray(grid.size)
    val weight = FloatArray(grid.size)
    var n = 0
    var total = 0f
    for (c in 0 until grid.size) {
        if (labels[c] != region || c == from) continue
        val d = hypot(grid.x(c) - grid.x(from), grid.y(c) - grid.y(from))
        if (d < minDistance) continue
        val far = .15f + d / diag
        val novelty = 1f / (1f + visits[grid.sector(c)])
        val edge = if (grid.col(c) == 0 || grid.col(c) == grid.cols - 1 || grid.row(c) == 0 || grid.row(c) == grid.rows - 1) 1.6f else 1f
        val wgt = far * far * novelty * edge
        cand[n] = c; weight[n] = wgt; total += wgt; n++
    }
    if (n == 0) return -1
    var pick = random.nextFloat() * total
    var chosen = cand[n - 1]
    for (k in 0 until n) { pick -= weight[k]; if (pick <= 0f) { chosen = cand[k]; break } }
    // lembra por onde andou; a memória vai esquecendo aos poucos
    visits[grid.sector(chosen)]++
    if (visits.sum() > 24) for (k in visits.indices) visits[k] /= 2
    return chosen
}

/** Para onde sair: [hop] = pular ou voar até lá (cercado), senão andar. */
class Escape(val cell: Int, val hop: Boolean)

/**
 * Se ele está em cima de algo, fora da área ou cercado num cantinho, para onde sair; null quando está livre
 * e com espaço para andar. Em cima de algo: o lugar livre mais perto (anda se for perto, pula se for longe).
 * Cercado: pula para a maior região livre.
 */
fun escapeFrom(grid: NavGrid, x: Float, y: Float, random: Random): Escape? {
    val (labels, sizes) = grid.regions()
    val roomy = sizes.indices.filter { sizes[it] >= CORNERED_CELLS }
    if (roomy.isEmpty()) return null
    val me = Area(x, y, x + grid.w, y + grid.h)
    val a = grid.area
    val blocked = me.l < a.l - .5f || me.t < a.t - .5f || me.r > a.r + .5f || me.b > a.b + .5f ||
        grid.obstacles.any { it.intersects(me) }
    if (!blocked) {
        val here = grid.nearestFree(x, y)
        if (here < 0 || sizes[labels[here]] >= CORNERED_CELLS) return null
        val biggest = roomy.maxBy { sizes[it] }
        return Escape((0 until grid.size).filter { labels[it] == biggest }.random(random), hop = true)
    }
    var best = -1
    var bd = Float.POSITIVE_INFINITY
    for (c in 0 until grid.size) {
        if (labels[c] < 0 || labels[c] !in roomy) continue
        val d = hypot(grid.x(c) - x, grid.y(c) - y)
        if (d < bd) { bd = d; best = c }
    }
    return Escape(best, hop = bd > max(grid.w, grid.h) * 2.5f)
}

/** Empacado: quer andar e não sai do lugar (menos de [minMove]) por [limitMs]. */
class StuckWatch(private val limitMs: Long = 1_500, private val minMove: Float) {
    private var ax = Float.NaN
    private var ay = Float.NaN
    private var at = 0L

    fun reset() { ax = Float.NaN }

    fun update(x: Float, y: Float, now: Long): Boolean {
        if (ax.isNaN() || hypot(x - ax, y - ay) > minMove) {
            ax = x; ay = y; at = now
            return false
        }
        return now - at >= limitMs
    }
}

/**
 * Tira o ponto (x, y) de dentro de qualquer obstáculo, pelo lado mais perto, com [pad] de folga.
 * Escreve em [out] (sem alocar: roda por quadro para o bichinho). true quando precisou mexer.
 */
fun pushOut(x: Float, y: Float, obstacles: List<Area>, pad: Float, out: FloatArray): Boolean {
    var px = x
    var py = y
    var moved = false
    // duas voltas: sair de um pode cair em outro encostado
    for (pass in 0 until 2) {
        var hit = false
        for (k in obstacles.indices) {
            val o = obstacles[k]
            if (px <= o.l - pad || px >= o.r + pad || py <= o.t - pad || py >= o.b + pad) continue
            val dl = px - (o.l - pad)
            val dr = (o.r + pad) - px
            val dt = py - (o.t - pad)
            val db = (o.b + pad) - py
            val m = min(min(dl, dr), min(dt, db))
            when (m) {
                dt -> py = o.t - pad
                db -> py = o.b + pad
                dl -> px = o.l - pad
                else -> px = o.r + pad
            }
            hit = true
            moved = true
        }
        if (!hit) break
    }
    out[0] = px
    out[1] = py
    return moved
}

/** A célula alcançável a partir de [from] cujo centro do robô fica mais perto de (tx, ty); -1 se não houver. */
fun NavGrid.nearestReachable(from: Int, tx: Float, ty: Float): Int {
    if (!isFree(from)) return -1
    val (labels, _) = regions()
    var best = -1
    var bd = Float.POSITIVE_INFINITY
    for (c in 0 until size) {
        if (labels[c] != labels[from]) continue
        val d = hypot(x(c) + w / 2 - tx, y(c) + h / 2 - ty)
        if (d < bd) { bd = d; best = c }
    }
    return best
}

/**
 * Trajeto de andar de [from] até [to] (cantos superiores esquerdos do robô): entra na grade pelo ponto livre
 * mais perto, segue a busca de caminho e sai no alvo; esticado e com as esquinas arredondadas.
 * null quando não dá para chegar andando (aí ele pula ou voa).
 */
fun planRoute(grid: NavGrid, from: Pair<Float, Float>, to: Pair<Float, Float>): List<Pair<Float, Float>>? {
    val s = grid.nearestFree(from.first, from.second)
    val g = grid.nearestFree(to.first, to.second)
    if (s < 0 || g < 0) return null
    val cells = grid.path(s, g) ?: return null
    val pts = ArrayList<Pair<Float, Float>>(cells.size + 2)
    pts += from
    for (c in cells) {
        val p = grid.x(c) to grid.y(c)
        if (p != pts.last()) pts += p
    }
    if (to != pts.last()) pts += to
    return smoothPath(pts, grid.w, grid.h, grid.obstacles, grid.area)
}

/** Guarda a última grade: só remonta quando a área, o tamanho dele ou os obstáculos mudam. */
class NavCache {
    private var area: Area? = null
    private var w = 0f
    private var h = 0f
    private var cell = 0f
    private var obstacles: List<Area>? = null
    private var grid: NavGrid? = null

    fun get(area: Area, w: Float, h: Float, obstacles: List<Area>, cell: Float): NavGrid? {
        if (area != this.area || w != this.w || h != this.h || cell != this.cell || obstacles != this.obstacles) {
            this.area = area; this.w = w; this.h = h; this.cell = cell; this.obstacles = obstacles
            grid = NavGrid.build(area, w, h, obstacles, cell)
        }
        return grid
    }
}
