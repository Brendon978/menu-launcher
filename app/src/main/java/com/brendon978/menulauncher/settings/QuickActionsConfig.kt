package com.brendon978.menulauncher.settings

/**
 * Atalhos rápidos que podem ficar embaixo do relógio; o nome é o que vai gravado.
 * Só o que um app comum faz sem permissão especial nova (rotação automática ficou de fora: pede WRITE_SETTINGS).
 */
enum class QuickAction(val label: String) {
    TORCH("Lanterna"),
    WIFI("Wi-Fi"),
    INTERNET("Internet"),
    DND("Não perturbe"),
    BLUETOOTH("Bluetooth"),
    SOUND("Som"),
    ALARM("Alarme"),
    TIMER("Timer"),
    CALCULATOR("Calculadora"),
    CAMERA("Câmera"),
    FOCUS("Modo foco"),
    LOCK("Bloquear tela"),
}

/** A fileira de atalhos: gravar, ler, pôr, tirar e mover, sempre sem repetir e com no máximo [MAX]. */
object QuickActionsOps {
    const val MAX = 6

    /** Os quatro de antes, para quem nunca mexeu. */
    val DEFAULT: List<QuickAction> = listOf(QuickAction.TORCH, QuickAction.WIFI, QuickAction.INTERNET, QuickAction.DND)

    fun encode(list: List<QuickAction>): String = list.joinToString(",") { it.name }

    /** null (nunca gravado) = [DEFAULT]; nome desconhecido e repetido são ignorados. */
    fun decode(text: String?): List<QuickAction> {
        if (text == null) return DEFAULT
        return text.split(',')
            .mapNotNull { name -> runCatching { QuickAction.valueOf(name.trim()) }.getOrNull() }
            .distinct()
            .take(MAX)
    }

    fun add(list: List<QuickAction>, a: QuickAction): List<QuickAction> =
        if (a in list || list.size >= MAX) list else list + a

    fun remove(list: List<QuickAction>, a: QuickAction): List<QuickAction> = list - a

    fun move(list: List<QuickAction>, from: Int, to: Int): List<QuickAction> {
        if (from !in list.indices || to !in list.indices) return list
        return list.toMutableList().apply { add(to, removeAt(from)) }
    }
}
