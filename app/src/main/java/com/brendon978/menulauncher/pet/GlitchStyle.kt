package com.brendon978.menulauncher.pet

import kotlin.random.Random

/*
 * Estúdio do Glitch: o visual (corpo, rosto, antena, cores, tamanho), o jeito de ser e o nome.
 * Tudo puro: a tela grava o que sai daqui e o desenho e o cérebro só leem.
 */

/** Formato do corpo; CLASSIC é o desenho de sempre. */
enum class BodyShape(val label: String) { CLASSIC("Clássico"), ROUND("Redondo"), TALL("Alto"), MINI("Mini") }

/** Olhos do rosto normal (as caras de emoção continuam as mesmas). */
enum class EyeStyle(val label: String) { SQUARE("Quadrados"), ROUND("Redondos"), VISOR("Visor"), LED("LED"), SLEEPY("Sonolentos"), ANIME("Anime") }

enum class AntennaStyle(val label: String) { BALL("Bolinha"), BOLT("Raio"), DOUBLE("Dupla"), NONE("Nenhuma") }

const val LOOK_SCALE_MIN = .8f
const val LOOK_SCALE_MAX = 1.3f

/**
 * O visual. Cores em ARGB; null = seguir a cor do traço (o padrão).
 * [outline] contorno do corpo, [eyeColor] o rosto na telinha, [detail] antena, LEDs, orelhas e acessório.
 */
data class GlitchLook(
    val body: BodyShape = BodyShape.CLASSIC,
    val scale: Float = 1f,
    val eyes: EyeStyle = EyeStyle.SQUARE,
    val antenna: AntennaStyle = AntennaStyle.BALL,
    val outline: Int? = null,
    val eyeColor: Int? = null,
    val detail: Int? = null,
)

fun clampLookScale(v: Float): Float = if (v.isNaN()) 1f else v.coerceIn(LOOK_SCALE_MIN, LOOK_SCALE_MAX)

/** "chave=valor;chave=valor": só letras, números, ponto e #, cabe no perfil das visitas. */
private fun pairs(s: String?): Map<String, String> =
    s.orEmpty().split(';').mapNotNull { p ->
        val i = p.indexOf('=')
        if (i <= 0) null else p.substring(0, i).trim() to p.substring(i + 1).trim()
    }.toMap()

private fun hex(c: Int): String = "#%08X".format(c)
private fun parseArgb(s: String?): Int? =
    s?.takeIf { Regex("#[0-9A-Fa-f]{8}").matches(it) }?.drop(1)?.toLong(16)?.toInt()

private inline fun <reified E : Enum<E>> enumOr(name: String?, def: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: def

object GlitchLookCodec {
    fun encode(l: GlitchLook): String = buildList {
        add("body=${l.body.name}")
        add("scale=${clampLookScale(l.scale)}")
        add("eyes=${l.eyes.name}")
        add("antenna=${l.antenna.name}")
        l.outline?.let { add("outline=${hex(it)}") }
        l.eyeColor?.let { add("eyeColor=${hex(it)}") }
        l.detail?.let { add("detail=${hex(it)}") }
    }.joinToString(";")

    /** Chave que falta ou valor estranho vale o padrão: visual antigo ou de versão nova não derruba nada. */
    fun decode(s: String?): GlitchLook {
        val p = pairs(s)
        val d = GlitchLook()
        return GlitchLook(
            body = enumOr(p["body"], d.body),
            scale = p["scale"]?.toFloatOrNull()?.let(::clampLookScale) ?: d.scale,
            eyes = enumOr(p["eyes"], d.eyes),
            antenna = enumOr(p["antenna"], d.antenna),
            outline = parseArgb(p["outline"]),
            eyeColor = parseArgb(p["eyeColor"]),
            detail = parseArgb(p["detail"]),
        )
    }
}

// ---- jeito de ser ----

/** Três controles de 0 a 1; 0,5 é o comportamento de sempre. */
data class GlitchTraits(val chatty: Float = .5f, val naughty: Float = .5f, val energy: Float = .5f)

object GlitchTraitsCodec {
    fun encode(t: GlitchTraits): String = "chatty=${t.chatty};naughty=${t.naughty};energy=${t.energy}"

    fun decode(s: String?): GlitchTraits {
        val p = pairs(s)
        val d = GlitchTraits()
        fun f(k: String, def: Float) = p[k]?.toFloatOrNull()?.takeIf { !it.isNaN() }?.coerceIn(0f, 1f) ?: def
        return GlitchTraits(f("chatty", d.chatty), f("naughty", d.naughty), f("energy", d.energy))
    }
}

/** Multiplicador de 0 a 2 (1 no meio): quanto mais, mais vezes. */
fun traitScale(v: Float): Float = v.coerceIn(0f, 1f) * 2f

/** Ritmo de 0,5 a 1,5 (1 no meio): energia nunca para o relógio dele de vez. */
fun traitPace(v: Float): Float = .5f + v.coerceIn(0f, 1f)

/** Chance de, numa travessura, mexer no relógio ou num favorito em vez de colar bilhete (antes, cara ou coroa). */
fun mischiefChance(naughty: Float): Float = (.5f * traitScale(naughty)).coerceAtMost(.9f)

/** Intervalo entre uma decisão e outra: mais energia, decide mais depressa. */
fun decisionGapMs(random: Random, energy: Float): Long {
    val base = random.nextLong(7_000, 13_000)
    val pace = traitPace(energy)
    return if (pace == 1f) base else (base / pace).toLong()
}

// ---- nome ----

const val GLITCH_DEFAULT_NAME = "Glitch"

/** Nome limpo, do tamanho que o servidor de visitas aceita; vazio volta a ser "Glitch". */
fun glitchName(raw: String): String =
    raw.filterNot { it.isISOControl() }.trim().take(VISIT_NAME_MAX).trim().ifBlank { GLITCH_DEFAULT_NAME }

/** O nome do Estúdio vale nas visitas; quem já tinha dado um nome lá e não mexeu no Estúdio fica com ele. */
fun visitName(glitchName: String, accountName: String): String =
    if (glitchName == GLITCH_DEFAULT_NAME && accountName.isNotBlank()) accountName else glitchName

/** Fala em que ele diz o próprio nome ("Glitch esteve aqui") com o nome que você deu. */
fun withName(line: String, name: String): String = if (name == GLITCH_DEFAULT_NAME) line else line.replace(GLITCH_DEFAULT_NAME, name)

// ---- conquistas ----

/** O que conta para liberar acessório. */
data class GlitchProgress(val focusDone: Int = 0, val bond: Float = 0f, val memoryBest: Int = 0, val flyBest: Int = 0)

private class Unlock(val text: String, val have: (GlitchProgress) -> Int, val need: Int, val percent: Boolean = false)

private fun unlockOf(a: Accessory): Unlock? = when (a) {
    Accessory.CAPE -> Unlock("Conclua 5 focos", { it.focusDone }, 5)
    Accessory.CROWN -> Unlock("Chegue a 85% de vínculo", { Math.round(it.bond * 100f) }, 85, percent = true)
    Accessory.GLASSES -> Unlock("Faça 6 na Memória", { it.memoryBest }, 6)
    Accessory.BEANIE -> Unlock("Passe 10 muros no Voo", { it.flyBest }, 10)
    else -> null
}

fun isUnlocked(a: Accessory, p: GlitchProgress): Boolean = unlockOf(a)?.let { it.have(p) >= it.need } ?: true

/** "Conclua 5 focos"; null para o que já nasce liberado. */
fun lockText(a: Accessory): String? = unlockOf(a)?.text

/** Quanto falta, para o cadeado: "3 de 5", "60 de 85%". */
fun unlockProgress(a: Accessory, p: GlitchProgress): String? = unlockOf(a)?.let { u ->
    "${u.have(p).coerceAtMost(u.need)} de ${u.need}${if (u.percent) "%" else ""}"
}
