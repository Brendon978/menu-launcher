package com.brendon978.menulauncher.settingsui

import com.brendon978.menulauncher.settings.IconStyle
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.doubleTapChoice
import com.brendon978.menulauncher.settings.effectiveClock
import com.brendon978.menulauncher.settings.listensDoubleTap
import com.brendon978.menulauncher.wallpaper.WallpaperInterval
import java.text.Normalizer

/** As telas dos Ajustes: a principal e as cinco dos cartões (mais o Estilo). */
enum class SettingsPage(val title: String) {
    MAIN("Ajustes"),
    STYLE("Estilo"),
    HOME("Tela inicial"),
    GLITCH("Glitch"),
    /** Aberto pela seção Glitch (e pelo menu dele): não é cartão da principal. */
    STUDIO("Estúdio do Glitch"),
    WALLPAPER("Papel de parede"),
    GESTURES("Gestos e atalhos"),
    SYSTEM("Sistema"),
}

/** Uma opção dos Ajustes: onde mora, o nome e a descrição curta (o que a busca lê e a linha mostra). */
data class SettingItem(val id: String, val page: SettingsPage, val title: String, val hint: String, val keywords: String = "")

/** Todas as opções, numa lista só: a tela usa o título e a descrição daqui, e a busca procura aqui. */
object SettingsCatalog {
    private fun style(id: String, title: String, hint: String, kw: String = "") = SettingItem(id, SettingsPage.STYLE, title, hint, kw)
    private fun home(id: String, title: String, hint: String, kw: String = "") = SettingItem(id, SettingsPage.HOME, title, hint, kw)
    private fun glitch(id: String, title: String, hint: String, kw: String = "") = SettingItem(id, SettingsPage.GLITCH, title, hint, kw)
    private fun studio(id: String, title: String, hint: String, kw: String = "") = SettingItem(id, SettingsPage.STUDIO, title, hint, kw)
    private fun wall(id: String, title: String, hint: String, kw: String = "") = SettingItem(id, SettingsPage.WALLPAPER, title, hint, kw)
    private fun gest(id: String, title: String, hint: String, kw: String = "") = SettingItem(id, SettingsPage.GESTURES, title, hint, kw)
    private fun sys(id: String, title: String, hint: String, kw: String = "") = SettingItem(id, SettingsPage.SYSTEM, title, hint, kw)

    val items: List<SettingItem> = listOf(
        style("presets", "Temas prontos", "Um toque troca layout, cor, relógio, fontes e ícones.", "tema preset cyber noite papel terminal arcade"),
        style("layout", "Layout", "Uma mão, grade, painel, minimal ou console.", "modo tela inicial"),
        style("clock", "Relógio", "Estilo do relógio da tela inicial.", "hora analógico flip neon binário"),
        style("clockPosition", "Posição do relógio", "Onde o relógio fica na tela.", "alinhamento centro esquerda direita topo"),
        style("clockFont", "Fonte do relógio", "A do estilo ou uma das embutidas.", "letra tipografia"),
        style("appFont", "Fonte do app", "Nomes dos apps, busca e menus.", "letra tipografia"),
        style("iconStyle", "Ícones dos apps", "Contorno, bloco arredondado ou bloco cheio.", "icone"),
        style("strokeColor", "Cor do traço", "A cor dos ícones, do relógio e das letras.", "hex"),
        style("strokeAuto", "Cor automática", "Muda com o horário ou com o papel de parede.", "dia noite"),
        style("panel", "Opções do Painel", "Lado da faixa e opacidade.", "painel lado opacidade transparência"),
        style("alphabetAutoHide", "Esconder a barra de letras", "Some depois de 2 s sem toque; toque na borda direita para ela voltar.", "alfabeto letras"),

        home("mostUsed", "Linha de mais usados", "Os apps que você mais abre, em cima dos favoritos (menos na grade)."),
        home("quickActions", "Atalhos rápidos", "Até 6 atalhos embaixo da data: lanterna, Wi-Fi, alarme, bloquear tela e outros.", "bluetooth som timer calculadora câmera"),
        home("nextEvent", "Próximo compromisso", "Da sua agenda, embaixo da data (pede acesso à agenda).", "calendário evento"),
        home("screenTime", "Tempo de tela", "Discreto, embaixo da data (pede o acesso a uso de apps).", "uso"),
        home("note", "Bloco de notas", "Uma nota curta na tela inicial; tocar edita.", "anotação"),
        home("music", "Player de música", "Mostra o que está tocando, com os controles.", "musica tocando player"),
        home("contacts", "Atalhos de contatos", "Até 4 contatos como iniciais na tela inicial; tocar abre o contato.", "pessoas"),
        home("searchContacts", "Contatos na busca", "Encontra pessoas ao buscar (pede acesso aos contatos)."),
        home("timeProfiles", "Favoritos por horário", "Listas diferentes de dia, no trabalho e à noite.", "perfil"),
        home("favorites", "Favoritos", "Adicionar vários de uma vez, arrastar para ordenar e tirar.", "ordem adicionar apps"),
        home("hiddenApps", "Apps escondidos", "Apps que não aparecem na lista nem na grade (a busca acha).", "ocultos mostrar"),

        glitch("showPet", "Glitch na tela inicial", "O robozinho que vive na sua tela.", "robô pet"),
        glitch("glitchNow", "Agora", "O que ele está fazendo, as vontades e o vínculo com você.", "energia tédio diário"),
        glitch("comments", "Comentários", "Ele comenta o app de onde você voltou, de vez em quando."),
        glitch("mischief", "Travessuras", "Ele entorta o relógio e empurra um favorito; cutucar faz ele arrumar."),
        glitch("studio", "Estúdio do Glitch", "Corpo, rosto, cores, acessórios, bichinho, nome e jeito de ser.", "visual aparência personalizar customizar roupa"),
        studio("studioBody", "Corpo", "Formato, antena e tamanho na tela.", "redondo alto mini antena tamanho"),
        studio("studioFace", "Rosto", "Olhos: quadrados, redondos, visor, LED, sonolentos ou anime.", "olhos"),
        studio("studioColors", "Cores do Glitch", "Contorno, olhos e detalhes, ou seguir a cor do traço.", "cor contorno olhos detalhe tema"),
        studio("accessory", "Acessório", "O que ele usa; alguns se ganham com focos, vínculo e recordes.", "chapéu boné óculos gorro capa coroa fone cachecol"),
        studio("buddy", "Bichinho", "Quem segue o Glitch.", "drone gato"),
        studio("glitchName", "Nome do Glitch", "Como ele se chama nas falas, no menu e nas visitas.", "nome apelido"),
        studio("traits", "Jeito de ser", "Falante, travesso e energia.", "personalidade falante travesso energia"),
        glitch("birthday", "Seu aniversário", "Dia e mês, para ele fazer festa.", "data"),
        glitch("weather", "Sua cidade, para o clima", "Só o nome da cidade vai para o Open-Meteo.", "clima tempo"),
        glitch("visits", "Visitas", "Seu Glitch visita o de um amigo.", "amigos código"),
        glitch("focus", "Modo foco", "O Glitch barra os apps que não estão liberados.", "concentração timer"),
        glitch("focusAllowed", "Liberados no foco", "Apps que continuam abrindo no foco."),
        glitch("glitchReset", "Zerar o Glitch", "Ele esquece vínculo, vontades e diário.", "resetar apagar"),

        wall("wallpaperPick", "Escolher imagem ou vídeo", "Imagem: inicial, bloqueio ou as duas. Vídeo ou GIF: animado.", "papel de parede fundo"),
        wall("lockGlitch", "Glitch na tela de bloqueio", "Escolha o fundo; a digital e as notificações continuam normais.", "papel de parede bloqueio"),
        wall("wallpaperFolder", "Pasta do papel de parede", "Troca a tela inicial com as imagens de uma pasta.", "papel de parede muda"),
        wall("wallpaperInterval", "Intervalo da troca", "De quanto em quanto tempo o papel de parede muda.", "papel de parede hora dia"),

        gest("gestureDown", "Deslizar para baixo", "No fundo da tela inicial.", "gesto"),
        gest("gestureUp", "Deslizar para cima", "No fundo da tela inicial.", "gesto"),
        gest("gestureDoubleTap", "Dois toques no fundo", "Toque duplo numa área vazia.", "gesto bloquear tela acessibilidade"),
        gest("swipeAppActions", "Deslizar um app para o lado", "Na lista da tela inicial, abre as mesmas opções de segurar o app.", "gesto"),
        gest("ai", "IA", "O app de IA conectado ao símbolo da tela inicial.", "assistente"),

        sys("defaultHome", "Tela inicial padrão", "Definir o menu-launcher como tela inicial do celular.", "launcher"),
        sys("backupExport", "Exportar ajustes e o Glitch", "Salva tudo num arquivo de texto.", "backup"),
        sys("backupImport", "Importar de um arquivo", "Restaura um backup salvo antes.", "backup restaurar"),
        sys("update", "Procurar atualização", "Versão nova no GitHub; instalar passa pelo Android.", "versão"),
    )

    private val byId = items.associateBy { it.id }

    operator fun get(id: String): SettingItem = byId.getValue(id)
}

private val MARKS = Regex("\\p{M}+")

/** Minúsculas e sem acento: "Música" e "musica" são a mesma coisa. */
internal fun fold(text: String): String = MARKS.replace(Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD), "")

/**
 * Busca nos ajustes: cada palavra digitada precisa aparecer no título, na descrição, nas palavras-chave
 * ou no nome da tela. Quem bate no título vem primeiro; o resto fica na ordem da lista.
 */
fun searchSettings(query: String, items: List<SettingItem> = SettingsCatalog.items): List<SettingItem> {
    val words = fold(query).split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return emptyList()
    return items
        .filter { item ->
            val all = fold("${item.title} ${item.hint} ${item.keywords} ${item.page.title}")
            words.all { it in all }
        }
        .sortedBy { item -> if (words.all { it in fold(item.title) }) 0 else 1 }
}

private fun IconStyle.short(): String = when (this) {
    IconStyle.OUTLINE -> "Contorno"
    IconStyle.TILE -> "Bloco"
    IconStyle.SOLID -> "Bloco cheio"
}

/** A linha de baixo de cada cartão da tela principal: o que está escolhido agora. */
fun pageSummary(page: SettingsPage, settings: LauncherSettings, version: String): String = when (page) {
    SettingsPage.MAIN -> ""
    SettingsPage.STYLE -> "${settings.mode.label} · ${settings.effectiveClock().label} · ${settings.iconStyle.short()}"
    SettingsPage.HOME -> {
        val on = listOfNotNull(
            "Mais usados".takeIf { settings.showMostUsed },
            "Atalhos".takeIf { settings.showQuickActions },
            "Compromisso".takeIf { settings.showNextEvent },
            "Tempo de tela".takeIf { settings.showScreenTime },
            "Nota".takeIf { settings.showNote },
            "Música".takeIf { settings.showMusic },
            "Contatos".takeIf { settings.showContacts },
        )
        when {
            on.isEmpty() -> "Só os favoritos"
            on.size <= 2 -> on.mapIndexed { i, s -> if (i == 0) s else s.lowercase() }.joinToString(", ")
            else -> "${on[0]}, ${on[1].lowercase()} +${on.size - 2}"
        }
    }
    SettingsPage.GLITCH -> (if (settings.showPet) "Na tela" else "Escondido") + " · foco de ${settings.focusMinutes} min"
    SettingsPage.WALLPAPER ->
        if (settings.wallpaperInterval == WallpaperInterval.OFF) "Troca automática desligada"
        else "Troca ${settings.wallpaperInterval.label.replaceFirstChar { it.lowercase() }}"
    SettingsPage.GESTURES -> buildList {
        add(settings.gestureDown.action.label)
        add(settings.gestureUp.action.label)
        if (settings.listensDoubleTap()) add(settings.doubleTapChoice().action.label)
    }.joinToString(" · ")
    SettingsPage.SYSTEM -> "Versão $version · backup"
    SettingsPage.STUDIO -> "${settings.glitchName} · ${settings.glitchLook.body.label}"
}

/** Desfaz um tema pronto: volta só o que o tema troca e mantém o que mudou depois por outro caminho. */
fun undoPreset(current: LauncherSettings, before: LauncherSettings): LauncherSettings = current.copy(
    mode = before.mode,
    strokeColor = before.strokeColor,
    strokeAuto = before.strokeAuto,
    clockStyle = before.clockStyle,
    clockFont = before.clockFont,
    appFont = before.appFont,
    iconStyle = before.iconStyle,
)
