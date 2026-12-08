package com.brendon978.menulauncher.pet

import com.brendon978.menulauncher.apps.AppKey
import kotlin.random.Random

/** Durações do modo foco, em minutos. */
val FOCUS_MINUTES = listOf(15, 25, 50)

/** Valor gravado que não é uma das durações volta para 25. */
fun focusMinutesOrDefault(m: Int): Int = if (m in FOCUS_MINUTES) m else 25

/** Quanto o vínculo sobe a cada foco concluído. */
const val FOCUS_BOND_GAIN = .03f

/** Furou o foco: ele fica emburrado este tempo quando você volta. */
const val FOCUS_SULK_MS = 6_000L

/**
 * O modo foco, gravado para sobreviver a reinício do launcher.
 * [endsAt] em epoch ms (0 = sem foco); [completed] e [broken] contam desde sempre.
 */
data class FocusState(
    val endsAt: Long = 0L,
    val minutes: Int = 0,
    val completed: Int = 0,
    val broken: Int = 0,
)

/** Regras do foco, sem relógio próprio: quem chama passa o [now]. */
object GlitchFocus {
    fun start(s: FocusState, minutes: Int, now: Long): FocusState = s.copy(endsAt = now + minutes * 60_000L, minutes = minutes)

    /** Parar antes da hora não conta como concluído (nem como furado). */
    fun stop(s: FocusState): FocusState = s.copy(endsAt = 0L, minutes = 0)

    fun isActive(s: FocusState, now: Long): Boolean = s.endsAt > now

    /** Fora do foco tudo abre; dentro, só os liberados. */
    fun canOpen(s: FocusState, now: Long, packageName: String, allowed: Set<String>): Boolean =
        !isActive(s, now) || packageName in allowed

    /** Telefone, Mensagens e Câmera (os padrões) mais os que você marcou; por pacote, para valer na Pasta Segura também. */
    fun allowedPackages(defaults: Collection<AppKey>, marked: Collection<AppKey>): Set<String> =
        (defaults + marked).mapTo(mutableSetOf()) { it.packageName }

    private fun remainingMs(s: FocusState, now: Long): Long = (s.endsAt - now).coerceAtLeast(0L)

    /** "12 min", arredondado para cima: com 30 s faltando ainda é "1 min". */
    fun remainingText(s: FocusState, now: Long): String = "${(remainingMs(s, now) + 59_999L) / 60_000L} min"

    /** Contador discreto perto dele: "24:59". */
    fun clock(s: FocusState, now: Long): String {
        val sec = (remainingMs(s, now) + 999L) / 1_000L
        return "%d:%02d".format(sec / 60, sec % 60)
    }

    /** Passou da hora: encerra e conta um concluído; o [Boolean] diz se acabou agora (uma vez só). */
    fun settle(s: FocusState, now: Long): Pair<FocusState, Boolean> =
        if (s.endsAt > 0L && now >= s.endsAt) s.copy(endsAt = 0L, completed = s.completed + 1) to true else s to false

    /** Abriu mesmo assim: só conta, o foco continua. */
    fun breakFocus(s: FocusState): FocusState = s.copy(broken = s.broken + 1)

    fun bondAfterDone(bond: Float): Float = (bond + FOCUS_BOND_GAIN).coerceIn(0f, 1f)

    /** O que ele fala quando barra um app; na primeira vez do foco ensina a furar. */
    fun blockedLine(s: FocusState, now: Long, first: Boolean, random: Random): String {
        val left = remainingText(s, now)
        val line = if (first) "Foco! Faltam $left." else BLOCKED_LINES.random(random).format(left)
        return if (first) "$line Segura o app pra abrir mesmo assim." else line
    }
}

private val BLOCKED_LINES = listOf(
    "Foco! Faltam %s.",
    "Nada disso: faltam %s.",
    "Segura aí, faltam %s.",
    "Tô de guarda! Faltam %s.",
    "Depois! Faltam %s.",
)

val FOCUS_START_LINES = listOf("Modo foco! Eu seguro as pontas.", "Foco ligado. Ninguém passa!", "Pode ir, eu fico de guarda.")
val FOCUS_DONE_LINES = listOf("Foco concluído!", "Mandou bem! Acabou o foco.", "Missão cumprida!")
val FOCUS_BROKE_LINES = listOf("Hmpf. Furou o foco...", "Tá, tá... eu vi.", "Combinado era combinado.")
