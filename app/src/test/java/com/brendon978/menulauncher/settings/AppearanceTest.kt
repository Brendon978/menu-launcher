package com.brendon978.menulauncher.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceTest {
    @Test fun temaCyberViraPainelLaranjaComRelogioDisplay() {
        val s = applyPreset(LauncherSettings(strokeAuto = StrokeAuto.BY_TIME, favorites = emptyList()), Preset.CYBER)
        assertEquals(HomeMode.PANEL, s.mode)
        assertEquals(0xFFFF7A1A.toInt(), s.strokeColor)
        assertEquals(StrokeAuto.OFF, s.strokeAuto)
        assertEquals(ClockStyle.DISPLAY, s.clockStyle)
    }

    @Test fun cadaTemaAplicaModoCorERelogio() {
        val noite = applyPreset(LauncherSettings(mode = HomeMode.GRID), Preset.NOITE)
        assertEquals(Triple(HomeMode.ONE_HAND, 0xFFA0C4FF.toInt(), ClockStyle.CLASSIC), Triple(noite.mode, noite.strokeColor, noite.clockStyle))
        val papel = applyPreset(LauncherSettings(), Preset.PAPEL)
        assertEquals(Triple(HomeMode.MINIMAL, 0xFFE8E2D4.toInt(), ClockStyle.SERIF), Triple(papel.mode, papel.strokeColor, papel.clockStyle))
        val terminal = applyPreset(LauncherSettings(), Preset.TERMINAL)
        assertEquals(Triple(HomeMode.CONSOLE, 0xFF8FD3B6.toInt(), ClockStyle.MONO), Triple(terminal.mode, terminal.strokeColor, terminal.clockStyle))
    }

    @Test fun temaNaoMexeNoResto() {
        val before = LauncherSettings(showMusic = false, noteText = "x", panelSide = PanelSide.RIGHT, panelOpacity = .5f)
        val after = applyPreset(before, Preset.NOITE)
        assertEquals(
            before.copy(
                mode = after.mode, strokeColor = after.strokeColor, clockStyle = after.clockStyle,
                clockFont = after.clockFont, appFont = after.appFont, iconStyle = after.iconStyle,
            ),
            after,
        )
    }

    @Test fun temaTrazFontesEEstiloDeIcone() {
        val cyber = applyPreset(LauncherSettings(appFont = LauncherFont.MONOTON), Preset.CYBER)
        assertEquals(LauncherFont.SPACE_GROTESK, cyber.clockFont)
        assertEquals(LauncherFont.SPACE_GROTESK, cyber.appFont)
        assertEquals(IconStyle.TILE, cyber.iconStyle)
    }

    @Test fun temaArcade() {
        val s = applyPreset(LauncherSettings(appFont = LauncherFont.INTER, iconStyle = IconStyle.TILE), Preset.ARCADE)
        assertEquals(HomeMode.GRID, s.mode)
        assertEquals(0xFFFF4D6D.toInt(), s.strokeColor)
        assertEquals(ClockStyle.DOTS, s.clockStyle)
        assertEquals(LauncherFont.PRESS_START, s.clockFont)
        // o nome dos apps volta para a fonte do sistema (pixel em texto pequeno cansa)
        assertEquals(null, s.appFont)
        assertEquals(IconStyle.SOLID, s.iconStyle)
        assertEquals(Preset.ARCADE, currentPreset(s))
    }

    @Test fun temaDeixaDeValerQuandoTrocaFonteOuIcone() {
        val s = applyPreset(LauncherSettings(), Preset.NOITE)
        assertEquals(null, currentPreset(s.copy(iconStyle = IconStyle.SOLID)))
        assertEquals(null, currentPreset(s.copy(clockFont = LauncherFont.ORBITRON)))
    }

    @Test fun consoleSoAceitaFonteMonoNoRelogio() {
        assertEquals(null, LauncherSettings(mode = HomeMode.CONSOLE, clockFont = LauncherFont.PLAYFAIR).effectiveClockFont())
        assertEquals(LauncherFont.JETBRAINS_MONO, LauncherSettings(mode = HomeMode.CONSOLE, clockFont = LauncherFont.JETBRAINS_MONO).effectiveClockFont())
        assertEquals(LauncherFont.PLAYFAIR, LauncherSettings(mode = HomeMode.GRID, clockFont = LauncherFont.PLAYFAIR).effectiveClockFont())
    }

    @Test fun temaAtualReconhecido() {
        assertEquals(Preset.PAPEL, currentPreset(applyPreset(LauncherSettings(), Preset.PAPEL)))
        assertEquals(null, currentPreset(applyPreset(LauncherSettings(), Preset.PAPEL).copy(strokeAuto = StrokeAuto.BY_TIME)))
    }

    @Test fun relogioSemEscolhaDependeDoModo() {
        assertEquals(ClockStyle.CLASSIC, LauncherSettings().effectiveClock())
        assertEquals(ClockStyle.DISPLAY, LauncherSettings(mode = HomeMode.PANEL).effectiveClock())
        assertEquals(ClockStyle.THIN, LauncherSettings(mode = HomeMode.PANEL, clockStyle = ClockStyle.THIN).effectiveClock())
        // o console é sempre mono
        assertEquals(ClockStyle.MONO, LauncherSettings(mode = HomeMode.CONSOLE, clockStyle = ClockStyle.THIN).effectiveClock())
    }

    @Test fun opacidadeDoPainelFicaNaFaixa() {
        assertEquals(.4f, clampPanelOpacity(.1f), 0f)
        assertEquals(.95f, clampPanelOpacity(2f), 0f)
        assertEquals(.6f, clampPanelOpacity(.6f), 0f)
        assertEquals(LauncherSettings().panelOpacity, clampPanelOpacity(Float.NaN), 0f)
    }

    @Test fun nomeNoConsole() {
        assertEquals("whatsapp", consoleName("WhatsApp"))
        assertEquals("google-play-store", consoleName("Google Play Store"))
        assertEquals("câmera", consoleName("Câmera"))
        assertEquals("samsung-shop", consoleName("  Samsung   Shop "))
        assertEquals("app", consoleName("   "))
    }

    @Test fun eixosDoRelogioPorLayout() {
        assertEquals(ClockAxes(horizontal = true, vertical = true), clockAxes(HomeMode.ONE_HAND))
        assertEquals(ClockAxes(horizontal = true, vertical = false), clockAxes(HomeMode.GRID))
        assertEquals(ClockAxes(horizontal = true, vertical = true), clockAxes(HomeMode.MINIMAL))
        assertEquals(false, clockAxes(HomeMode.PANEL).any)
        assertEquals(false, clockAxes(HomeMode.CONSOLE).any)
    }

    @Test fun posicaoPadraoDoRelogioPorLayout() {
        assertEquals(ClockAlignH.START to ClockAlignV.TOP, defaultClockAlign(HomeMode.ONE_HAND))
        assertEquals(ClockAlignH.START to ClockAlignV.TOP, defaultClockAlign(HomeMode.GRID))
        assertEquals(ClockAlignH.CENTER to ClockAlignV.TOP, defaultClockAlign(HomeMode.MINIMAL))
    }

    @Test fun posicaoDoRelogioQueVale() {
        val s = LauncherSettings(clockAlignH = ClockAlignH.END, clockAlignV = ClockAlignV.CENTER)
        assertEquals(ClockAlignH.END, s.copy(mode = HomeMode.ONE_HAND).effectiveClockAlignH())
        assertEquals(ClockAlignV.CENTER, s.copy(mode = HomeMode.MINIMAL).effectiveClockAlignV())
        // a grade só aceita o eixo horizontal
        assertEquals(ClockAlignH.END, s.copy(mode = HomeMode.GRID).effectiveClockAlignH())
        assertEquals(ClockAlignV.TOP, s.copy(mode = HomeMode.GRID).effectiveClockAlignV())
        // painel e console ignoram
        assertEquals(ClockAlignH.START, s.copy(mode = HomeMode.PANEL).effectiveClockAlignH())
        assertEquals(ClockAlignV.TOP, s.copy(mode = HomeMode.CONSOLE).effectiveClockAlignV())
        // sem escolha: o padrão do layout
        assertEquals(ClockAlignH.CENTER, LauncherSettings(mode = HomeMode.MINIMAL).effectiveClockAlignH())
    }
}

class ClockBlockTopTest {
    @Test fun topoFicaNaBase() {
        assertEquals(24f, clockBlockTop(ClockAlignV.TOP, 800f, 100f, 24f, 400f), 0f)
    }

    @Test fun tercoECentro() {
        // centro do bloco no terço: 800/3 - 50
        assertEquals(800f / 3 - 50f, clockBlockTop(ClockAlignV.UPPER_THIRD, 800f, 100f, 24f, 800f), 1e-3f)
        assertEquals(350f, clockBlockTop(ClockAlignV.CENTER, 800f, 100f, 24f, 800f), 0f)
    }

    @Test fun naoInvadeALista() {
        // a lista começa em 400: o bloco de 100 para em 300
        assertEquals(300f, clockBlockTop(ClockAlignV.CENTER, 800f, 100f, 24f, 400f), 0f)
    }

    @Test fun blocoGrandeNuncaSobeAcimaDaBase() {
        assertEquals(24f, clockBlockTop(ClockAlignV.CENTER, 800f, 700f, 24f, 400f), 0f)
    }
}
