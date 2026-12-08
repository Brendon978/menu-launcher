package com.brendon978.menulauncher.settings

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.brendon978.menulauncher.apps.AppKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Gravação no DataStore: o que entra volta igual, e chave que não existe cai no padrão. */
class SettingsPrefsTest {
    @Test fun semChaveCaiNosPadroes() {
        val s = emptyPreferences().toSettings()
        assertEquals(HomeMode.ONE_HAND, s.mode)
        assertNull(s.clockStyle)
        assertEquals(PanelSide.LEFT, s.panelSide)
        assertEquals(.75f, s.panelOpacity, 0f)
    }

    @Test fun layoutsNovosEOpcoesDoPainelVoltamIguais() {
        HomeMode.entries.forEach { mode ->
            val s = LauncherSettings(mode = mode, clockStyle = ClockStyle.MONO, panelSide = PanelSide.RIGHT, panelOpacity = .55f)
            val p = mutablePreferencesOf().apply { writeSettings(s) }
            val back = p.toSettings()
            assertEquals(mode, back.mode)
            assertEquals(ClockStyle.MONO, back.clockStyle)
            assertEquals(PanelSide.RIGHT, back.panelSide)
            assertEquals(.55f, back.panelOpacity, 0f)
        }
    }

    @Test fun relogioSemEscolhaNaoGravaNada() {
        val p = mutablePreferencesOf().apply { writeSettings(LauncherSettings(clockStyle = ClockStyle.THIN)) }
        p.writeSettings(LauncherSettings(clockStyle = null))
        assertNull(p.toSettings().clockStyle)
    }

    @Test fun valorEstranhoCaiNoPadrao() {
        val p = mutablePreferencesOf(
            stringPreferencesKey("mode") to "SPACESHIP",
            stringPreferencesKey("clock_style") to "GOTICO",
            stringPreferencesKey("panel_side") to "MEIO",
            floatPreferencesKey("panel_opacity") to 7f,
        )
        val s = p.toSettings()
        assertEquals(HomeMode.ONE_HAND, s.mode)
        assertNull(s.clockStyle)
        assertEquals(PanelSide.LEFT, s.panelSide)
        assertEquals(.95f, s.panelOpacity, 0f)
    }

    @Test fun focoVoltaIgual() {
        val app = AppKey("com.spotify.music", "Main", 0)
        val p = mutablePreferencesOf().apply { writeSettings(LauncherSettings(focusMinutes = 15, focusAllowed = setOf(app))) }
        val s = p.toSettings()
        assertEquals(15, s.focusMinutes)
        assertEquals(setOf(app), s.focusAllowed)
    }

    @Test fun focoSemChaveOuEstranhoCaiNoPadrao() {
        assertEquals(25, emptyPreferences().toSettings().focusMinutes)
        assertEquals(25, mutablePreferencesOf(intPreferencesKey("focus_minutes") to 99).toSettings().focusMinutes)
    }

    @Test fun iconesEFontesSemChaveCaemNoPadrao() {
        val s = emptyPreferences().toSettings()
        assertEquals(IconStyle.OUTLINE, s.iconStyle)
        assertNull(s.clockFont)
        assertNull(s.appFont)
    }

    @Test fun iconesEFontesVoltamIguais() {
        val s = LauncherSettings(iconStyle = IconStyle.SOLID, clockFont = LauncherFont.MONOTON, appFont = LauncherFont.MANROPE)
        val back = mutablePreferencesOf().apply { writeSettings(s) }.toSettings()
        assertEquals(IconStyle.SOLID, back.iconStyle)
        assertEquals(LauncherFont.MONOTON, back.clockFont)
        assertEquals(LauncherFont.MANROPE, back.appFont)
    }

    @Test fun fonteDeVoltaParaOPadraoApagaAChave() {
        val p = mutablePreferencesOf().apply { writeSettings(LauncherSettings(clockFont = LauncherFont.INTER, appFont = LauncherFont.INTER)) }
        p.writeSettings(LauncherSettings())
        assertNull(p.toSettings().clockFont)
        assertNull(p.toSettings().appFont)
    }

    @Test fun iconesEFontesComValorEstranhoCaemNoPadrao() {
        val s = mutablePreferencesOf(
            stringPreferencesKey("icon_style") to "HOLOGRAMA",
            stringPreferencesKey("clock_font") to "COMIC_SANS",
            stringPreferencesKey("app_font") to "",
        ).toSettings()
        assertEquals(IconStyle.OUTLINE, s.iconStyle)
        assertNull(s.clockFont)
        assertNull(s.appFont)
    }

    @Test fun posicaoDoRelogioVoltaIgualEPadraoSemChave() {
        val back = mutablePreferencesOf().apply { writeSettings(LauncherSettings(clockAlignH = ClockAlignH.CENTER, clockAlignV = ClockAlignV.UPPER_THIRD)) }.toSettings()
        assertEquals(ClockAlignH.CENTER, back.clockAlignH)
        assertEquals(ClockAlignV.UPPER_THIRD, back.clockAlignV)
        assertNull(emptyPreferences().toSettings().clockAlignH)
        assertNull(emptyPreferences().toSettings().clockAlignV)
    }

    @Test fun posicaoDoRelogioEstranhaCaiNoPadrao() {
        val s = mutablePreferencesOf(
            stringPreferencesKey("clock_align_h") to "DIAGONAL",
            stringPreferencesKey("clock_align_v") to "FUNDO",
        ).toSettings()
        assertNull(s.clockAlignH)
        assertNull(s.clockAlignV)
    }

    @Test fun barraDeLetrasEscondeVoltaIgualEPadraoLigado() {
        assertEquals(true, emptyPreferences().toSettings().alphabetAutoHide)
        val back = mutablePreferencesOf().apply { writeSettings(LauncherSettings(alphabetAutoHide = false)) }.toSettings()
        assertEquals(false, back.alphabetAutoHide)
    }

    @Test fun estudioDoGlitchGravaEVoltaComPadraoQuandoNaoExiste() {
        val d = emptyPreferences().toSettings()
        assertEquals("Glitch", d.glitchName)
        assertEquals(com.brendon978.menulauncher.pet.GlitchLook(), d.glitchLook)
        assertEquals(com.brendon978.menulauncher.pet.GlitchTraits(), d.glitchTraits)
        val s = LauncherSettings(
            glitchName = "Zé",
            glitchLook = com.brendon978.menulauncher.pet.GlitchLook(eyes = com.brendon978.menulauncher.pet.EyeStyle.ANIME, scale = .8f, eyeColor = 0xFF00FF00.toInt()),
            glitchTraits = com.brendon978.menulauncher.pet.GlitchTraits(energy = 1f),
        )
        val back = mutablePreferencesOf().apply { writeSettings(s) }.toSettings()
        assertEquals(s.glitchName, back.glitchName)
        assertEquals(s.glitchLook, back.glitchLook)
        assertEquals(s.glitchTraits, back.glitchTraits)
    }
}
