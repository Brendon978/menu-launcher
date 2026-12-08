package com.brendon978.menulauncher.home.clock

/** Hora e minuto de agora; [is24h] segue o ajuste do sistema. */
data class ClockTime(val hour: Int, val minute: Int, val is24h: Boolean = true) {
    /** "08:23" (24 h) ou "8:23". */
    val text: String
        get() {
            val h = if (is24h) hour.toString().padStart(2, '0') else ((hour + 11) % 12 + 1).toString()
            return h + ":" + minute.toString().padStart(2, '0')
        }
}

private val UNITS = listOf(
    "zero", "um", "dois", "três", "quatro", "cinco", "seis", "sete", "oito", "nove",
    "dez", "onze", "doze", "treze", "catorze", "quinze", "dezesseis", "dezessete", "dezoito", "dezenove",
)
private val TENS = listOf("", "", "vinte", "trinta", "quarenta", "cinquenta")

/** Hora é feminina: "uma", "duas". */
private val HOURS = listOf("", "uma", "duas", "três", "quatro", "cinco", "seis", "sete", "oito", "nove", "dez", "onze")

private fun number(n: Int): String = when {
    n < 20 -> UNITS[n]
    n % 10 == 0 -> TENS[n / 10]
    else -> TENS[n / 10] + " e " + UNITS[n % 10]
}

/** A hora falada em pt-BR: "oito e vinte e três", "meio-dia e meia", "uma hora". */
fun timeInWords(hour: Int, minute: Int): String {
    val h = ((hour % 24) + 24) % 24
    val name = when (h) {
        0 -> "meia-noite"
        12 -> "meio-dia"
        else -> HOURS[h % 12]
    }
    return when {
        minute == 0 && (h == 0 || h == 12) -> name
        minute == 0 -> if (h % 12 == 1) "$name hora" else "$name horas"
        minute == 30 -> "$name e meia"
        else -> "$name e ${number(minute)}"
    }
}

/** Segmentos acesos de cada dígito: bit 0 = a (topo), b, c, d (base), e, f, g (meio). */
private val SEGMENTS = intArrayOf(0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F)

/** Segmentos acesos de um dígito no mostrador de 7 segmentos: bit 0 = a (topo) ... bit 6 = g (meio). */
fun sevenSegments(digit: Int): Int = SEGMENTS.getOrElse(digit) { 0 }

private fun bits(value: Int, count: Int): List<Boolean> = (count - 1 downTo 0).map { (value shr it) and 1 == 1 }

/** Relógio binário em BCD: colunas H dezena (2), H unidade (4), M dezena (3), M unidade (4), do bit mais alto ao mais baixo. */
fun binaryColumns(hour: Int, minute: Int): List<List<Boolean>> =
    listOf(bits(hour / 10, 2), bits(hour % 10, 4), bits(minute / 10, 3), bits(minute % 10, 4))

/** Quanto do dia já passou, de 0 (meia-noite) a quase 1. */
fun dayFraction(hour: Int, minute: Int): Float = (hour * 60 + minute) / 1440f

private val DOT_GLYPHS = mapOf(
    '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
    '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
    '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
    '3' to listOf("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
    '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
    '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
    '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
    '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
    '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
    '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
    ':' to listOf("0", "0", "1", "0", "1", "0", "0"),
)

/** Matriz de pontos 5x7 (":" tem uma coluna) de um caractere do relógio; desconhecido = vazio. */
fun dotGlyph(c: Char): List<String> = DOT_GLYPHS[c] ?: List(7) { "00000" }
