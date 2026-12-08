package com.brendon978.menulauncher.pet

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.brendon978.menulauncher.home.ScreenNag
import org.junit.Assert.assertEquals
import org.junit.Test

/** O foco e os comentários de tempo de tela sobrevivem a reinício do launcher. */
class GlitchFocusStoreTest {
    @Test fun semNadaGravadoNaoTemFoco() {
        assertEquals(FocusState(), emptyPreferences().toFocus())
        assertEquals(ScreenNag(), emptyPreferences().toScreenNag())
    }

    @Test fun focoVoltaIgual() {
        val s = FocusState(endsAt = 1_800_000_000_000L, minutes = 50, completed = 7, broken = 2)
        val p = mutablePreferencesOf().apply { writeFocus(s) }
        assertEquals(s, p.toFocus())
    }

    @Test fun comentariosDoDiaVoltamIguais() {
        val n = ScreenNag(day = 20261208, commented = setOf(2, 4))
        val p = mutablePreferencesOf().apply { writeScreenNag(n) }
        assertEquals(n, p.toScreenNag())
    }

    @Test fun gravarUmNaoApagaOOutro() {
        val s = FocusState(endsAt = 5L, minutes = 15)
        val n = ScreenNag(day = 1, commented = setOf(2))
        val p = mutablePreferencesOf().apply { writeFocus(s); writeScreenNag(n) }
        assertEquals(s, p.toFocus())
        assertEquals(n, p.toScreenNag())
    }
}
