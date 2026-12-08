package com.brendon978.menulauncher.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent

/**
 * Serviço de acessibilidade mínimo, só para "Bloquear tela" nos gestos e nos atalhos.
 * Não recebe eventos nem lê a tela (ver res/xml/lock_service.xml); fica desligado até você ligar
 * em Configurações > Acessibilidade > menu-launcher. Alguns apps de banco (ex.: Nubank) bloqueiam o uso
 * com qualquer acessibilidade ligada: por isso ele é opcional.
 */
class LockService : AccessibilityService() {
    override fun onServiceConnected() { instance = this }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        @Volatile private var instance: LockService? = null

        /** Ligado em Acessibilidade e conectado agora. */
        val enabled: Boolean get() = instance != null

        /** Bloqueia a tela; false se o serviço não estiver ligado. */
        fun lock(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
    }
}

/**
 * "Bloquear tela" de um gesto ou atalho: com o serviço ligado, bloqueia; desligado, pede para a tela
 * inicial mostrar a folha que explica e leva à Acessibilidade.
 */
object LockRequest {
    val showHelp = kotlinx.coroutines.flow.MutableStateFlow(false)

    fun run() {
        if (!LockService.lock()) showHelp.value = true
    }
}
