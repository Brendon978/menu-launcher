package com.brendon978.menulauncher.pet

/** O que dá para pedir ao Glitch no menu (toque duplo nele). [label] curto, cabe numa linha do cartão; [game] é o jogo que a ação começa. */
enum class PlayAction(val label: String, val game: GameKind? = null) {
    BALL("Bola", GameKind.PASS),
    TICKLE("Cócegas"),
    MEMORY("Memória", GameKind.MEMORY),
    FLY("Voo", GameKind.FLY),
    DUEL("Duelo", GameKind.DUEL),
    JOKENPO("Jokenpô", GameKind.JOKENPO),
    HIDE("Esconde", GameKind.HIDE),
    TAG("Pega-pega", GameKind.TAG),
    BUBBLES("Bolhas", GameKind.BUBBLES),
    BUGS("Bugs", GameKind.BUGS),
    PHOTO("Foto"),
    FOCUS("Foco"),
    TALK("Falar"),
    /** Abre o Estúdio do Glitch (visual e jeito de ser) nos Ajustes. */
    LOOK("Visual"),
}

/** Um bloco do menu, com o título pequeno em cima. */
data class MenuSection(val title: String, val actions: List<PlayAction>)

/**
 * Seções do menu, sempre nesta ordem: Brincar, Jogos e Fazer.
 * Foco só aparece quando alguém atende o pedido ([canFocus]); falar, só com uma IA escolhida ([canTalk]).
 */
fun playMenuSections(canTalk: Boolean, canFocus: Boolean): List<MenuSection> = listOf(
    MenuSection("Brincar", listOf(PlayAction.BALL, PlayAction.TICKLE)),
    MenuSection(
        "Jogos",
        listOf(PlayAction.MEMORY, PlayAction.FLY, PlayAction.DUEL, PlayAction.JOKENPO, PlayAction.HIDE, PlayAction.TAG, PlayAction.BUBBLES, PlayAction.BUGS),
    ),
    MenuSection("Fazer", buildList {
        add(PlayAction.PHOTO)
        add(PlayAction.LOOK)
        if (canFocus) add(PlayAction.FOCUS)
        if (canTalk) add(PlayAction.TALK)
    }),
)

/** Vínculo (0 a 1, às vezes fora disso na memória antiga) como fração da barrinha do cabeçalho. */
fun bondFraction(bond: Float): Float = bond.coerceIn(0f, 1f)
