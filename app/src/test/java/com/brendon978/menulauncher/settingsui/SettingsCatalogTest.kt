package com.brendon978.menulauncher.settingsui

import com.brendon978.menulauncher.settings.ClockStyle
import com.brendon978.menulauncher.settings.GestureAction
import com.brendon978.menulauncher.settings.GestureChoice
import com.brendon978.menulauncher.settings.HomeMode
import com.brendon978.menulauncher.settings.IconStyle
import com.brendon978.menulauncher.settings.LauncherFont
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.Preset
import com.brendon978.menulauncher.settings.StrokeAuto
import com.brendon978.menulauncher.settings.applyPreset
import com.brendon978.menulauncher.wallpaper.WallpaperInterval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCatalogTest {
    private val ids = SettingsCatalog.items.map { it.id }

    @Test fun idsSaoUnicos() {
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun cadaTelaTemOpcoesEaPrincipalNenhuma() {
        SettingsPage.entries.filter { it != SettingsPage.MAIN }.forEach { p ->
            assertTrue("$p sem opções", SettingsCatalog.items.any { it.page == p })
        }
        assertTrue(SettingsCatalog.items.none { it.page == SettingsPage.MAIN })
    }

    @Test fun buscaIgnoraAcentoEMaiuscula() {
        val r = searchSettings("MUSICA")
        assertEquals("music", r.first().id)
        assertEquals(SettingsPage.HOME, r.first().page)
    }

    @Test fun buscaAchaPelaDescricao() {
        assertTrue(searchSettings("lanterna").any { it.id == "quickActions" })
    }

    @Test fun todasAsPalavrasPrecisamBater() {
        val r = searchSettings("cor auto")
        assertTrue(r.any { it.id == "strokeAuto" })
        assertTrue(r.none { it.id == "strokeColor" && "auto" !in it.title.lowercase() + it.hint.lowercase() + it.keywords })
    }

    @Test fun tituloVemAntesDaDescricao() {
        val r = searchSettings("papel")
        assertEquals(SettingsPage.WALLPAPER, r.first().page)
    }

    @Test fun vazioNaoAchaNada() {
        assertTrue(searchSettings("  ").isEmpty())
        assertTrue(searchSettings("xyzqw").isEmpty())
    }

    @Test fun barraDeLetrasFicaNoEstilo() {
        assertEquals(SettingsPage.STYLE, SettingsCatalog["alphabetAutoHide"].page)
    }

    @Test fun resumoDoEstilo() {
        val s = LauncherSettings(mode = HomeMode.PANEL, clockStyle = ClockStyle.DISPLAY, iconStyle = IconStyle.TILE)
        assertEquals("Painel · Display · Bloco", pageSummary(SettingsPage.STYLE, s, "0.5.0"))
        assertEquals("Uma mão · Clássico · Contorno", pageSummary(SettingsPage.STYLE, LauncherSettings(), "0.5.0"))
    }

    @Test fun resumoDaTelaInicial() {
        assertEquals("Só os favoritos", pageSummary(SettingsPage.HOME, LauncherSettings(showMusic = false), "x"))
        assertEquals("Música", pageSummary(SettingsPage.HOME, LauncherSettings(), "x"))
        val muitos = LauncherSettings(showMostUsed = true, showQuickActions = true, showNote = true, showMusic = true)
        assertEquals("Mais usados, atalhos +2", pageSummary(SettingsPage.HOME, muitos, "x"))
    }

    @Test fun resumoDoGlitch() {
        assertEquals("Na tela · foco de 25 min", pageSummary(SettingsPage.GLITCH, LauncherSettings(), "x"))
        assertEquals("Escondido · foco de 50 min", pageSummary(SettingsPage.GLITCH, LauncherSettings(showPet = false, focusMinutes = 50), "x"))
    }

    @Test fun resumoDoPapelDeParede() {
        assertEquals("Troca automática desligada", pageSummary(SettingsPage.WALLPAPER, LauncherSettings(), "x"))
        assertEquals("Troca todo dia", pageSummary(SettingsPage.WALLPAPER, LauncherSettings(wallpaperInterval = WallpaperInterval.DAILY), "x"))
    }

    @Test fun resumoDosGestos() {
        assertEquals("Cortina · Busca", pageSummary(SettingsPage.GESTURES, LauncherSettings(), "x"))
        val s = LauncherSettings(gestureDoubleTap = GestureChoice(GestureAction.TORCH))
        assertEquals("Cortina · Busca · Lanterna", pageSummary(SettingsPage.GESTURES, s, "x"))
    }

    @Test fun resumoDoSistema() {
        assertEquals("Versão 0.5.0 · backup", pageSummary(SettingsPage.SYSTEM, LauncherSettings(), "0.5.0"))
    }

    @Test fun desfazerTemaVoltaSoOQueOTemaMudou() {
        val antes = LauncherSettings(mode = HomeMode.GRID, strokeColor = 0xFF123456.toInt(), strokeAuto = StrokeAuto.BY_TIME, appFont = LauncherFont.INTER)
        val depois = applyPreset(antes, Preset.CYBER).copy(showNote = true)
        val desfeito = undoPreset(depois, antes)
        assertEquals(antes.copy(showNote = true), desfeito)
    }
}
