package com.brendon978.menulauncher.settings

import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.wallpaper.WallpaperInterval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupTest {
    private val a = AppKey("com.a", "A", 0)
    private val b = AppKey("com.b", "B", 10)

    @Test fun idaEVoltaGuardaTudo() {
        val s = LauncherSettings(
            mode = HomeMode.GRID, favorites = listOf(a, b), strokeColor = 0xFF7FB7A4.toInt(),
            iconOverrides = mapOf(a to "google_chrome"), showMusic = false, firstRunDone = true,
            aiPackage = "com.brendon.iris", aiActivity = "x.Main", aiX = .3f, aiY = .7f,
            showPet = false, glitchAccessory = "CAP", customLabels = mapOf(b to "Meu B"), hiddenApps = setOf(a),
            folders = mapOf("Jogos" to listOf(a, b)),
            showMostUsed = true, showQuickActions = true, showNextEvent = true,
        )
        assertEquals(s, Backup.decode(Backup.encode(s)))
    }

    @Test fun rodadaTresVaiNoBackup() {
        val s = LauncherSettings(
            wallpaperFolder = "content://x/tree/primary%3AFundos", wallpaperInterval = WallpaperInterval.SIX_HOURS,
            wallpaperLastChange = 1_800_000_000_000L, wallpaperLastImage = "praia.jpg",
            strokeAuto = StrokeAuto.BY_TIME, strokeDay = 0xFF7FB7A4.toInt(), strokeNight = 0xFFC9A27E.toInt(),
            gestureDown = GestureChoice(GestureAction.TORCH), gestureUp = GestureChoice(GestureAction.APP, b),
            gestureDoubleTap = GestureChoice(GestureAction.CAMERA),
            swipeAppActions = true, showNote = true, noteText = "pão = 2\nleite #1 ✓", showScreenTime = true,
            showContacts = true, contactShortcuts = listOf(ContactShortcut("content://com.android.contacts/contacts/lookup/ab/1", "Maria = Silva")),
        )
        assertEquals(s, Backup.decode(Backup.encode(s)))
    }

    @Test fun backupAntigoCaiNosPadroes() {
        assertEquals(LauncherSettings(), Backup.decode("menu-launcher-backup=1"))
    }

    @Test fun backupAntigoComApagarTelaViraNada() {
        val s = Backup.decode("menu-launcher-backup=1\ndoubleTapLock=true")!!
        assertEquals(GestureAction.NONE, s.doubleTapChoice().action)
    }

    @Test fun arquivoEstranhoNaoQuebra() {
        assertNull(Backup.decode("isso não é um backup"))
    }

    @Test fun nomesComCaracteresEspeciais() {
        val s = LauncherSettings(customLabels = mapOf(a to "Ação = é\\n#1 ✓"))
        assertEquals(s.customLabels, Backup.decode(Backup.encode(s))!!.customLabels)
    }

    @Test fun usoVaiNoBackup() {
        val s = LauncherSettings(usage = mapOf(a to 3.5f, b to .25f))
        assertEquals(s.usage, Backup.decode(Backup.encode(s))!!.usage)
    }

    @Test fun layoutERelogioVaoNoBackup() {
        val s = LauncherSettings(mode = HomeMode.CONSOLE, clockStyle = ClockStyle.DISPLAY, panelSide = PanelSide.RIGHT, panelOpacity = .62f)
        assertEquals(s, Backup.decode(Backup.encode(s)))
        val painel = LauncherSettings(mode = HomeMode.PANEL)
        assertEquals(painel, Backup.decode(Backup.encode(painel)))
    }

    @Test fun backupSemAsChavesNovasCaiNosPadroes() {
        val s = Backup.decode("menu-launcher-backup=1\nmode=MINIMAL")!!
        assertEquals(HomeMode.MINIMAL, s.mode)
        assertNull(s.clockStyle)
        assertEquals(PanelSide.LEFT, s.panelSide)
        assertEquals(.75f, s.panelOpacity, 0f)
    }

    @Test fun opacidadeForaDaFaixaNoBackupFicaNaFaixa() {
        assertEquals(.4f, Backup.decode("menu-launcher-backup=1\npanelOpacity=0.01")!!.panelOpacity, 0f)
    }

    @Test fun focoVaiNoBackup() {
        val s = LauncherSettings(focusMinutes = 50, focusAllowed = setOf(a, b))
        assertEquals(s, Backup.decode(Backup.encode(s)))
    }

    @Test fun focoAntigoOuEstranhoCaiNoPadrao() {
        val s = Backup.decode("menu-launcher-backup=1\nfocusMinutes=7")!!
        assertEquals(25, s.focusMinutes)
        assertEquals(emptySet<AppKey>(), s.focusAllowed)
    }

    @Test fun iconesEFontesVaoNoBackup() {
        val s = LauncherSettings(iconStyle = IconStyle.TILE, clockFont = LauncherFont.PRESS_START, appFont = LauncherFont.COMFORTAA)
        assertEquals(s, Backup.decode(Backup.encode(s)))
    }

    @Test fun backupSemIconesEFontesCaiNoPadrao() {
        val s = Backup.decode("menu-launcher-backup=1\nmode=GRID")!!
        assertEquals(IconStyle.OUTLINE, s.iconStyle)
        assertNull(s.clockFont)
        assertNull(s.appFont)
    }

    @Test fun backupComIconesEFontesEstranhosCaiNoPadrao() {
        val s = Backup.decode("menu-launcher-backup=1\niconStyle=3D\nclockFont=WINGDINGS\nappFont=")!!
        assertEquals(IconStyle.OUTLINE, s.iconStyle)
        assertNull(s.clockFont)
        assertNull(s.appFont)
    }

    @Test fun posicaoDoRelogioVaiNoBackup() {
        val s = LauncherSettings(clockAlignH = ClockAlignH.END, clockAlignV = ClockAlignV.CENTER)
        assertEquals(s, Backup.decode(Backup.encode(s)))
        val semChave = Backup.decode("menu-launcher-backup=1\nmode=MINIMAL")!!
        assertNull(semChave.clockAlignH)
        assertNull(semChave.clockAlignV)
        val estranho = Backup.decode("menu-launcher-backup=1\nclockAlignH=MEIO\nclockAlignV=")!!
        assertNull(estranho.clockAlignH)
        assertNull(estranho.clockAlignV)
    }

    @Test fun barraDeLetrasVaiNoBackup() {
        val s = LauncherSettings(alphabetAutoHide = false)
        assertEquals(s, Backup.decode(Backup.encode(s)))
        assertEquals(true, Backup.decode("menu-launcher-backup=1")!!.alphabetAutoHide)
        assertEquals(true, Backup.decode("menu-launcher-backup=1\nalphabetAutoHide=talvez")!!.alphabetAutoHide)
    }

    @Test fun estudioDoGlitchVaiNoBackup() {
        val s = LauncherSettings(
            glitchName = "Bit",
            glitchLook = com.brendon978.menulauncher.pet.GlitchLook(
                com.brendon978.menulauncher.pet.BodyShape.TALL, 1.1f, com.brendon978.menulauncher.pet.EyeStyle.SLEEPY,
                com.brendon978.menulauncher.pet.AntennaStyle.NONE, detail = 0xFFFFD166.toInt(),
            ),
            glitchTraits = com.brendon978.menulauncher.pet.GlitchTraits(chatty = .1f, naughty = .9f, energy = .3f),
        )
        assertEquals(s, Backup.decode(Backup.encode(s)))
        val old = Backup.decode("menu-launcher-backup=1")!!
        assertEquals("Glitch", old.glitchName)
        assertEquals(com.brendon978.menulauncher.pet.GlitchLook(), old.glitchLook)
        assertEquals(com.brendon978.menulauncher.pet.GlitchTraits(), old.glitchTraits)
    }
}
