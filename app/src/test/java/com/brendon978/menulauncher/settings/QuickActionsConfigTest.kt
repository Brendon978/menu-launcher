package com.brendon978.menulauncher.settings

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.junit.Assert.assertEquals
import org.junit.Test

class QuickActionsConfigTest {
    private val padrao = listOf(QuickAction.TORCH, QuickAction.WIFI, QuickAction.INTERNET, QuickAction.DND)

    @Test fun semChaveSaoOsQuatroDeAntes() {
        assertEquals(padrao, QuickActionsOps.decode(null))
        assertEquals(padrao, LauncherSettings().quickActions)
        assertEquals(padrao, emptyPreferences().toSettings().quickActions)
    }

    @Test fun valorInvalidoERepetidoSaoIgnorados() {
        assertEquals(listOf(QuickAction.TORCH, QuickAction.ALARM), QuickActionsOps.decode("TORCH,FOO,ALARM,TORCH"))
    }

    @Test fun listaVaziaGravadaContinuaVazia() {
        assertEquals(emptyList<QuickAction>(), QuickActionsOps.decode(""))
    }

    @Test fun noMaximoSeis() {
        val todos = QuickAction.entries.joinToString(",") { it.name }
        assertEquals(QuickActionsOps.MAX, QuickActionsOps.decode(todos).size)
        assertEquals(6, QuickActionsOps.MAX)
    }

    @Test fun idaEVolta() {
        val l = listOf(QuickAction.LOCK, QuickAction.CAMERA, QuickAction.FOCUS)
        assertEquals(l, QuickActionsOps.decode(QuickActionsOps.encode(l)))
    }

    @Test fun adicionarSemRepetirNemPassarDeSeis() {
        assertEquals(padrao + QuickAction.ALARM, QuickActionsOps.add(padrao, QuickAction.ALARM))
        assertEquals(padrao, QuickActionsOps.add(padrao, QuickAction.WIFI))
        val cheio = padrao + QuickAction.ALARM + QuickAction.TIMER
        assertEquals(cheio, QuickActionsOps.add(cheio, QuickAction.CAMERA))
    }

    @Test fun tirarEMover() {
        assertEquals(listOf(QuickAction.TORCH, QuickAction.INTERNET, QuickAction.DND), QuickActionsOps.remove(padrao, QuickAction.WIFI))
        assertEquals(listOf(QuickAction.WIFI, QuickAction.INTERNET, QuickAction.TORCH, QuickAction.DND), QuickActionsOps.move(padrao, 0, 2))
        assertEquals(padrao, QuickActionsOps.move(padrao, 0, 9))
    }

    @Test fun gravaNoDataStore() {
        val s = LauncherSettings(quickActions = listOf(QuickAction.SOUND, QuickAction.LOCK))
        val p = mutablePreferencesOf().apply { writeSettings(s) }
        assertEquals(s.quickActions, p.toSettings().quickActions)
        val vazio = mutablePreferencesOf().apply { writeSettings(LauncherSettings(quickActions = emptyList())) }
        assertEquals(emptyList<QuickAction>(), vazio.toSettings().quickActions)
        val estranho = mutablePreferencesOf(stringPreferencesKey("quick_actions") to "NADA,BLUETOOTH")
        assertEquals(listOf(QuickAction.BLUETOOTH), estranho.toSettings().quickActions)
    }

    @Test fun vaiNoBackupJuntoComOBloqueio() {
        val s = LauncherSettings(
            quickActions = listOf(QuickAction.TIMER, QuickAction.CALCULATOR),
            gestureDoubleTap = GestureChoice(GestureAction.LOCK),
            gestureUp = GestureChoice(GestureAction.LOCK),
        )
        assertEquals(s, Backup.decode(Backup.encode(s)))
        assertEquals(LauncherSettings().quickActions, Backup.decode("menu-launcher-backup=1")!!.quickActions)
    }

    @Test fun bloquearTelaVoltaDoTexto() {
        assertEquals(GestureChoice(GestureAction.LOCK), GestureChoice.decode("LOCK"))
        assertEquals("Bloquear tela", GestureAction.LOCK.label)
    }
}
