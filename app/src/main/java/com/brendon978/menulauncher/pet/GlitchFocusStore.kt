package com.brendon978.menulauncher.pet

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.brendon978.menulauncher.home.ScreenNag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Arquivo separado do cérebro: o Glitch da tela salva a memória inteira e não pode apagar o foco. */
private val Context.focusStore by preferencesDataStore(name = "glitch_focus")

private object FK {
    val endsAt = longPreferencesKey("focus_ends_at")
    val minutes = intPreferencesKey("focus_minutes")
    val completed = intPreferencesKey("focus_completed")
    val broken = intPreferencesKey("focus_broken")
    val nagDay = intPreferencesKey("screen_nag_day")
    val nagLimits = stringSetPreferencesKey("screen_nag_limits")
}

internal fun Preferences.toFocus(): FocusState = FocusState(
    endsAt = this[FK.endsAt] ?: 0L,
    minutes = this[FK.minutes] ?: 0,
    completed = this[FK.completed] ?: 0,
    broken = this[FK.broken] ?: 0,
)

internal fun MutablePreferences.writeFocus(s: FocusState) {
    this[FK.endsAt] = s.endsAt
    this[FK.minutes] = s.minutes
    this[FK.completed] = s.completed
    this[FK.broken] = s.broken
}

internal fun Preferences.toScreenNag(): ScreenNag =
    ScreenNag(this[FK.nagDay] ?: 0, this[FK.nagLimits]?.mapNotNull { it.toIntOrNull() }?.toSet().orEmpty())

internal fun MutablePreferences.writeScreenNag(n: ScreenNag) {
    this[FK.nagDay] = n.day
    this[FK.nagLimits] = n.commented.map { it.toString() }.toSet()
}

class GlitchFocusStore(private val context: Context) {
    val focus: Flow<FocusState> = context.focusStore.data.map { it.toFocus() }

    suspend fun updateFocus(f: (FocusState) -> FocusState): FocusState {
        var out = FocusState()
        context.focusStore.edit { out = f(it.toFocus()); it.writeFocus(out) }
        return out
    }

    suspend fun screenNag(): ScreenNag = context.focusStore.data.first().toScreenNag()

    suspend fun saveScreenNag(n: ScreenNag) {
        context.focusStore.edit { it.writeScreenNag(n) }
    }
}

/** O que a tela inicial pede para o Glitch dizer ou fazer por causa do foco e do tempo de tela. */
sealed interface FocusEvent {
    data class Say(val line: String, val ms: Long = 3_000L) : FocusEvent
    /** Você abriu um app barrado mesmo assim: na volta ele fica emburrado. */
    data object Broke : FocusEvent
    /** O foco terminou: festa e um pouco mais de vínculo. */
    data object Done : FocusEvent
}

object GlitchFocusLive {
    val events = MutableSharedFlow<FocusEvent>(extraBufferCapacity = 8)
    /** Quantos Glitches estão na tela agora (0 na grade ou com ele desligado): sem ele, o aviso vira Toast. */
    @Volatile var petsOnScreen = 0
    /**
     * Pedido de ligar o foco vindo do menu do Glitch. O cartão "Foco" só aparece com alguém ouvindo
     * (subscriptionCount > 0): quem coleta liga o foco como o gesto de foco já faz.
     */
    val requests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
}
