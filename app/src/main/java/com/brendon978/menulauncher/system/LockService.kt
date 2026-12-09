package com.brendon978.menulauncher.system

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * Serviço de acessibilidade mínimo, só para "Bloquear tela" nos gestos e nos atalhos.
 * Não recebe eventos nem lê a tela (ver res/xml/lock_service.xml). O bloqueio por acessibilidade
 * mantém a digital no próximo desbloqueio.
 *
 * O Nubank fecha com qualquer acessibilidade ligada. Por isso, com WRITE_SECURE_SETTINGS liberada
 * uma vez pelo computador (`adb shell pm grant <pacote> android.permission.WRITE_SECURE_SETTINGS`),
 * o launcher liga o serviço só no instante do bloqueio e desliga logo depois (ver [LockToggle]).
 */
class LockService : AccessibilityService() {
    override fun onServiceConnected() {
        instance = this
        if (LockToggle.pending) {
            LockToggle.pending = false
            performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            LockToggle.releaseSoon(applicationContext)
        }
    }
    override fun onUnbind(intent: Intent?): Boolean { instance = null; return super.onUnbind(intent) }
    override fun onDestroy() { instance = null; super.onDestroy() }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    companion object {
        @Volatile private var instance: LockService? = null

        /** Bloqueia a tela; false se o serviço não estiver conectado. */
        fun lock(): Boolean = instance?.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) ?: false
    }
}

/** Liga e desliga o [LockService] em Settings.Secure, quando a permissão foi liberada. */
object LockToggle {
    private const val CONNECT_TIMEOUT_MS = 3_000L
    private const val RELEASE_DELAY_MS = 400L
    private val main = Handler(Looper.getMainLooper())

    @Volatile var pending = false

    fun canManage(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    /** Liga o serviço; o bloqueio acontece quando ele conectar. Sem conexão no prazo, desliga de novo. */
    fun lockOnConnect(context: Context) {
        val app = context.applicationContext
        pending = true
        write(app) { current -> AccessibilityList.add(current, app.packageName, LockService::class.java.name) }
        Settings.Secure.putInt(app.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
        main.postDelayed({ if (pending) { pending = false; release(app) } }, CONNECT_TIMEOUT_MS)
    }

    /** Desliga depois de a ação de bloqueio chegar ao sistema. */
    fun releaseSoon(context: Context) {
        val app = context.applicationContext
        main.postDelayed({ release(app) }, RELEASE_DELAY_MS)
    }

    /** Desliga o serviço, se ligado (também o que ficou ligado à mão); espera um bloqueio em curso. */
    fun release(context: Context) {
        if (pending || !canManage(context)) return
        val cls = LockService::class.java.name
        val current = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        if (AccessibilityList.contains(current, context.packageName, cls)) {
            write(context) { AccessibilityList.remove(it, context.packageName, cls) }
        }
    }

    private fun write(context: Context, change: (String?) -> String) {
        val key = Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        runCatching {
            Settings.Secure.putString(context.contentResolver, key, change(Settings.Secure.getString(context.contentResolver, key)))
        }
    }
}

/**
 * "Bloquear tela" de um gesto ou atalho. Com a permissão liberada, liga o serviço, bloqueia e desliga;
 * sem ela, usa o serviço se você o ligou à mão, ou mostra a folha que explica.
 */
object LockRequest {
    val showHelp = kotlinx.coroutines.flow.MutableStateFlow(false)

    fun run(context: Context) {
        val managed = LockToggle.canManage(context)
        when {
            LockService.lock() -> if (managed) LockToggle.releaseSoon(context)
            managed -> LockToggle.lockOnConnect(context)
            else -> showHelp.value = true
        }
    }
}
