package com.brendon978.menulauncher.settings

import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.wallpaper.WallpaperInterval

/** Layouts da tela inicial; o nome é o que vai gravado. */
enum class HomeMode(val label: String) {
    ONE_HAND("Uma mão"),
    GRID("Grade"),
    PANEL("Painel"),
    MINIMAL("Minimal"),
    CONSOLE("Console"),
}

data class LauncherSettings(
    val mode: HomeMode = HomeMode.ONE_HAND,
    val favorites: List<AppKey> = emptyList(),
    val strokeColor: Int = 0xFFFFFFFF.toInt(),
    /** Cor do traço automática; desligada vale [strokeColor]. */
    val strokeAuto: StrokeAuto = StrokeAuto.OFF,
    /** Cor de dia (7h às 19h) no modo por horário. */
    val strokeDay: Int = 0xFFFFFFFF.toInt(),
    /** Cor de noite no modo por horário. */
    val strokeNight: Int = 0xFFE6E1D6.toInt(),
    /** valor = nome do drawable do Lawnicons */
    val iconOverrides: Map<AppKey, String> = emptyMap(),
    val showMusic: Boolean = true,
    val firstRunDone: Boolean = false,
    /** IA conectada (null = nenhuma). aiActivity é a que abre no toque. */
    val aiPackage: String? = null,
    val aiActivity: String? = null,
    /** Posição do símbolo da IA, em fração da tela (zona do polegar, à esquerda da barra de letras). */
    val aiX: Float = 0.70f,
    val aiY: Float = 0.55f,
    /** Robozinho na tela inicial (modo uma mão). */
    val showPet: Boolean = true,
    /** Nome do acessório do Glitch (enum Accessory). */
    val glitchAccessory: String = "NONE",
    /** Nomes que você deu aos apps ("Samsung Shop" -> "Shop"). */
    val customLabels: Map<AppKey, String> = emptyMap(),
    /** Apps escondidos da lista e da grade (a busca ainda acha). */
    val hiddenApps: Set<AppKey> = emptySet(),
    /** Pastas do modo grade: nome -> apps (na ordem em que entraram). */
    val folders: Map<String, List<AppKey>> = emptyMap(),
    /** Deslizar para baixo no fundo. */
    val gestureDown: GestureChoice = GestureChoice(GestureAction.NOTIFICATIONS),
    /** Deslizar para cima no fundo. */
    val gestureUp: GestureChoice = GestureChoice(GestureAction.SEARCH),
    /** Dois toques no fundo; null = ainda não escolhido (ver doubleTapChoice). */
    val gestureDoubleTap: GestureChoice? = null,
    /** Quanto você usa cada app (para a linha de mais usados). */
    val usage: Map<AppKey, Float> = emptyMap(),
    /** Linha com os apps mais usados em cima dos favoritos. */
    val showMostUsed: Boolean = false,
    /** Deslizar um app da lista para o lado abre as mesmas ações do toque longo. */
    val swipeAppActions: Boolean = false,
    /** Atalhos rápidos (lanterna, Wi-Fi, internet, não perturbe) embaixo da data. */
    val showQuickActions: Boolean = false,
    /** Bloco de notas rápido na tela inicial. */
    val showNote: Boolean = false,
    /** O texto da nota. */
    val noteText: String = "",
    /** Tempo de tela de hoje embaixo da data (pede o acesso a uso de apps). */
    val showScreenTime: Boolean = false,
    /** Atalhos de contatos na tela inicial. */
    val showContacts: Boolean = false,
    /** Os contatos escolhidos, na ordem em que entraram. */
    val contactShortcuts: List<ContactShortcut> = emptyList(),
    /** Próximo compromisso da agenda embaixo da data (pede acesso à agenda). */
    val showNextEvent: Boolean = false,
    /** Favoritos diferentes de dia, no trabalho e à noite. */
    val timeProfiles: Boolean = false,
    /** Lista de cada horário (nome de TimeProfile -> apps); vazia usa [favorites]. */
    val profileFavorites: Map<String, List<AppKey>> = emptyMap(),
    /** Contatos nos resultados da busca (pede acesso aos contatos). */
    val searchContacts: Boolean = false,
    /** O Glitch comenta o app de onde você voltou. */
    val glitchComments: Boolean = true,
    /** O Glitch apronta com o relógio e os favoritos. */
    val glitchMischief: Boolean = true,
    /** Seu aniversário, "dia/mês" (vazio = sem festa). */
    val birthday: String = "",
    /** Cidade para o clima do Glitch (vazia = ele não consulta a internet). */
    val weatherCity: String = "",
    /** Pasta do papel de parede que muda (URI da árvore; vazia = nenhuma). */
    val wallpaperFolder: String = "",
    /** Intervalo da troca; OFF não mexe no papel de parede. */
    val wallpaperInterval: WallpaperInterval = WallpaperInterval.OFF,
    /** Quando a última troca foi tentada, em milissegundos. */
    val wallpaperLastChange: Long = 0,
    /** Nome da última imagem aplicada (a próxima vem depois dela). */
    val wallpaperLastImage: String = "",
    /** Bichinho que segue o Glitch (enum Buddy). */
    val glitchBuddy: String = "DRONE",
    /** Estilo do relógio; null = o padrão do layout (ver effectiveClock). */
    val clockStyle: ClockStyle? = null,
    /** Borda onde fica a faixa do modo Painel. */
    val panelSide: PanelSide = PanelSide.LEFT,
    /** Opacidade do fundo da faixa do modo Painel (0,4 a 0,95). */
    val panelOpacity: Float = 0.75f,
    /** Duração do modo foco do Glitch (15, 25 ou 50 minutos). */
    val focusMinutes: Int = 25,
    /** Apps que abrem durante o foco, além de Telefone, Mensagens e Câmera. */
    val focusAllowed: Set<AppKey> = emptySet(),
    /** Como os ícones dos apps aparecem: só o contorno ou dentro de um bloco. */
    val iconStyle: IconStyle = IconStyle.OUTLINE,
    /** Fonte do relógio; null = a fonte própria do estilo escolhido. */
    val clockFont: LauncherFont? = null,
    /** Fonte dos nomes dos apps, da busca e dos menus; null = a fonte do sistema. */
    val appFont: LauncherFont? = null,
    /** Posição horizontal do relógio; null = a de cada layout (ver effectiveClockAlignH). */
    val clockAlignH: ClockAlignH? = null,
    /** Posição vertical do relógio; null = a de cada layout (ver effectiveClockAlignV). */
    val clockAlignV: ClockAlignV? = null,
    /** A barra de letras some depois de uns segundos sem toque (fica só uma alça na borda). */
    val alphabetAutoHide: Boolean = true,
    /** Atalhos rápidos embaixo do relógio, na ordem (até 6). */
    val quickActions: List<QuickAction> = QuickActionsOps.DEFAULT,
    /** Nome do Glitch (falas, menu dele, título dos Ajustes e visitas). */
    val glitchName: String = com.brendon978.menulauncher.pet.GLITCH_DEFAULT_NAME,
    /** Visual montado no Estúdio do Glitch; o padrão é o desenho de sempre. */
    val glitchLook: com.brendon978.menulauncher.pet.GlitchLook = com.brendon978.menulauncher.pet.GlitchLook(),
    /** Jeito de ser: falante, travesso e energia (0 a 1; 0,5 é o de sempre). */
    val glitchTraits: com.brendon978.menulauncher.pet.GlitchTraits = com.brendon978.menulauncher.pet.GlitchTraits(),
)
