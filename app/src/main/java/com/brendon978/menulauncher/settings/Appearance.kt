package com.brendon978.menulauncher.settings

/** Jeitos de desenhar o relógio da tela inicial; o nome é o que vai gravado. */
enum class ClockStyle(val label: String) {
    CLASSIC("Clássico"),
    DISPLAY("Display"),
    THIN("Fino"),
    MONO("Mono"),
    SERIF("Serifado"),
    ANALOG("Analógico"),
    RINGS("Anéis"),
    FLIP("Flip"),
    SEGMENT("Segmentos"),
    DOTS("Pontos"),
    WORDS("Por extenso"),
    GLITCH("Glitch"),
    NEON("Neon"),
    BINARY("Binário"),
    PROGRESS("Progresso"),
}

/** Como o ícone do app aparece; o nome é o que vai gravado. */
enum class IconStyle(val label: String) {
    OUTLINE("Contorno"),
    TILE("Bloco arredondado"),
    SOLID("Bloco cheio"),
}

/**
 * Fontes embutidas (todas OFL, em res/font). [text] = dá para ler um nome de app nela;
 * [mono] = largura fixa (a única que o Console aceita no relógio).
 */
enum class LauncherFont(val label: String, val text: Boolean = true, val mono: Boolean = false) {
    INTER("Inter"),
    MANROPE("Manrope"),
    SPACE_GROTESK("Space Grotesk"),
    PLAYFAIR("Playfair Display"),
    DM_SERIF("DM Serif Display"),
    CORMORANT("Cormorant Garamond"),
    ORBITRON("Orbitron"),
    RAJDHANI("Rajdhani"),
    JETBRAINS_MONO("JetBrains Mono", mono = true),
    PRESS_START("Press Start 2P"),
    COMFORTAA("Comfortaa"),
    BEBAS_NEUE("Bebas Neue"),
    MONOTON("Monoton", text = false),
}

/** Borda da tela onde a faixa do modo Painel encosta. */
enum class PanelSide(val label: String) { LEFT("Esquerda"), RIGHT("Direita") }

/** Temas prontos: um toque troca o layout, a cor do traço, o relógio, as fontes e os ícones. */
enum class Preset(
    val label: String,
    val mode: HomeMode,
    val color: Int,
    val clock: ClockStyle,
    val clockFont: LauncherFont?,
    val appFont: LauncherFont?,
    val iconStyle: IconStyle,
) {
    CYBER("Cyber", HomeMode.PANEL, 0xFFFF7A1A.toInt(), ClockStyle.DISPLAY, LauncherFont.SPACE_GROTESK, LauncherFont.SPACE_GROTESK, IconStyle.TILE),
    NOITE("Noite", HomeMode.ONE_HAND, 0xFFA0C4FF.toInt(), ClockStyle.CLASSIC, LauncherFont.INTER, LauncherFont.INTER, IconStyle.OUTLINE),
    PAPEL("Papel", HomeMode.MINIMAL, 0xFFE8E2D4.toInt(), ClockStyle.SERIF, LauncherFont.CORMORANT, LauncherFont.MANROPE, IconStyle.OUTLINE),
    TERMINAL("Terminal", HomeMode.CONSOLE, 0xFF8FD3B6.toInt(), ClockStyle.MONO, LauncherFont.JETBRAINS_MONO, LauncherFont.JETBRAINS_MONO, IconStyle.OUTLINE),
    ARCADE("Arcade", HomeMode.GRID, 0xFFFF4D6D.toInt(), ClockStyle.DOTS, LauncherFont.PRESS_START, null, IconStyle.SOLID),
}

const val PANEL_OPACITY_MIN = 0.4f
const val PANEL_OPACITY_MAX = 0.95f

/** Aplica um tema pronto: layout, cor fixa do traço (desliga a automática), relógio, fontes e ícones. O resto fica como estava. */
fun applyPreset(settings: LauncherSettings, preset: Preset): LauncherSettings =
    settings.copy(
        mode = preset.mode, strokeColor = preset.color, strokeAuto = StrokeAuto.OFF, clockStyle = preset.clock,
        clockFont = preset.clockFont, appFont = preset.appFont, iconStyle = preset.iconStyle,
    )

/** O tema que está valendo agora, se os ajustes batem com algum. */
fun currentPreset(settings: LauncherSettings): Preset? = Preset.entries.firstOrNull { applyPreset(settings, it) == settings }

/** O relógio que aparece: sem escolha, o Painel usa Display e os outros o Clássico; o Console é sempre mono. */
fun LauncherSettings.effectiveClock(): ClockStyle = when {
    mode == HomeMode.CONSOLE -> ClockStyle.MONO
    clockStyle != null -> clockStyle
    mode == HomeMode.PANEL -> ClockStyle.DISPLAY
    else -> ClockStyle.CLASSIC
}

/** Opacidade do Painel sempre na faixa permitida; valor inválido volta ao padrão. */
fun clampPanelOpacity(value: Float): Float =
    if (value.isNaN()) LauncherSettings().panelOpacity else value.coerceIn(PANEL_OPACITY_MIN, PANEL_OPACITY_MAX)

/** Nome do app como comando do Console: minúsculas e hífen no lugar de espaço ("Play Store" -> "play-store"). */
fun consoleName(label: String): String =
    label.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }.joinToString("-").ifEmpty { "app" }

/** A fonte do relógio que vale: o Console só aceita fonte de largura fixa (senão fica a mono do sistema). */
fun LauncherSettings.effectiveClockFont(): LauncherFont? =
    if (mode == HomeMode.CONSOLE) clockFont?.takeIf { it.mono } else clockFont

/** Posição horizontal do relógio na tela inicial; o nome é o que vai gravado. */
enum class ClockAlignH(val label: String) { START("Esquerda"), CENTER("Centro"), END("Direita") }

/** Posição vertical do relógio na tela inicial; o nome é o que vai gravado. */
enum class ClockAlignV(val label: String) { TOP("Topo"), UPPER_THIRD("Terço de cima"), CENTER("Centro") }

/** Em quais eixos o relógio de cada layout pode mudar de lugar (Painel e Console: preso à faixa/terminal). */
data class ClockAxes(val horizontal: Boolean, val vertical: Boolean) {
    val any: Boolean get() = horizontal || vertical
}

fun clockAxes(mode: HomeMode): ClockAxes = when (mode) {
    HomeMode.ONE_HAND, HomeMode.MINIMAL -> ClockAxes(horizontal = true, vertical = true)
    HomeMode.GRID -> ClockAxes(horizontal = true, vertical = false)
    HomeMode.PANEL, HomeMode.CONSOLE -> ClockAxes(horizontal = false, vertical = false)
}

/** Onde o relógio fica em cada layout quando você não escolheu nada. */
fun defaultClockAlign(mode: HomeMode): Pair<ClockAlignH, ClockAlignV> =
    (if (mode == HomeMode.MINIMAL) ClockAlignH.CENTER else ClockAlignH.START) to ClockAlignV.TOP

/** Posição horizontal que vale: a escolhida, se o layout aceita, senão a do layout. */
fun LauncherSettings.effectiveClockAlignH(): ClockAlignH =
    clockAlignH?.takeIf { clockAxes(mode).horizontal } ?: defaultClockAlign(mode).first

/** Posição vertical que vale: a escolhida, se o layout aceita, senão a do layout. */
fun LauncherSettings.effectiveClockAlignV(): ClockAlignV =
    clockAlignV?.takeIf { clockAxes(mode).vertical } ?: defaultClockAlign(mode).second

/**
 * Onde começa (de cima) o bloco do relógio, na mesma unidade das medidas: [base] no topo, centro do bloco
 * no primeiro terço ou no meio de [available]. Nunca passa de [maxBottom] (a lista de apps fica livre)
 * nem sobe acima de [base].
 */
fun clockBlockTop(v: ClockAlignV, available: Float, block: Float, base: Float, maxBottom: Float): Float {
    val wanted = when (v) {
        ClockAlignV.TOP -> base
        ClockAlignV.UPPER_THIRD -> available / 3 - block / 2
        ClockAlignV.CENTER -> available / 2 - block / 2
    }
    return minOf(wanted, maxBottom - block).coerceAtLeast(base)
}
