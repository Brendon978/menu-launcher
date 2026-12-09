package com.brendon978.menulauncher.home

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Toast
import android.media.AudioManager
import android.provider.AlarmClock
import android.provider.MediaStore
import com.brendon978.menulauncher.settings.QuickAction
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import kotlinx.coroutines.launch

/**
 * Os atalhos escolhidos nos Ajustes (padrão: lanterna, Wi-Fi, internet e não perturbe), embaixo da data,
 * na ordem da lista e no estilo de ícone escolhido.
 */
@Composable
fun QuickActions(color: Color, actions: List<QuickAction>, modifier: Modifier = Modifier, compact: Boolean = false) {
    if (actions.isEmpty()) return
    val context = LocalContext.current
    val torch = rememberTorch()
    val nm = remember { context.getSystemService(NotificationManager::class.java) }
    val dnd = com.brendon978.menulauncher.pet.rememberDoNotDisturb()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // compacto: cabe na faixa estreita do modo Painel (com 6 atalhos, todos encolhem um pouco)
    val size = when {
        compact && actions.size > 4 -> 26.dp
        compact -> 34.dp
        actions.size > 5 -> 38.dp
        else -> 40.dp
    }
    Row(modifier.padding(top = Space.m), horizontalArrangement = Arrangement.spacedBy(if (compact) Space.xs + 2.dp else Space.s)) {
        actions.forEach { a ->
            val active = when (a) {
                QuickAction.TORCH -> torch.on
                QuickAction.DND -> dnd
                else -> false
            }
            QuickButton(color, size, active = active, label = a.label, onClick = {
                when (a) {
                    QuickAction.TORCH -> torch.toggle()
                    QuickAction.DND -> toggleDnd(context, nm, dnd, scope)
                    else -> runQuickAction(context, a)
                }
            }) { drawQuickAction(a, it) }
        }
    }
}

/** Os atalhos que só abrem algo ou chamam o app; lanterna e não perturbe mudam estado e ficam no composable. */
fun runQuickAction(context: Context, a: QuickAction) {
    fun open(intent: Intent, fail: String) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { Toast.makeText(context, fail, Toast.LENGTH_SHORT).show() }
    }
    when (a) {
        QuickAction.WIFI -> context.startPanel(Settings.Panel.ACTION_WIFI)
        QuickAction.INTERNET -> context.startPanel(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        QuickAction.BLUETOOTH -> open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Não achei a tela de Bluetooth")
        QuickAction.SOUND -> cycleSound(context)
        QuickAction.ALARM -> open(Intent(AlarmClock.ACTION_SHOW_ALARMS), "Não achei o app de alarmes")
        QuickAction.TIMER -> open(Intent(AlarmClock.ACTION_SHOW_TIMERS), "Não achei o timer do relógio")
        QuickAction.CALCULATOR -> open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR), "Não achei a calculadora")
        QuickAction.CAMERA -> open(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Não achei o app de câmera")
        QuickAction.FOCUS -> com.brendon978.menulauncher.pet.GlitchFocusLive.requests.tryEmit(Unit)
        QuickAction.LOCK -> com.brendon978.menulauncher.system.LockRequest.run(context)
        QuickAction.TORCH, QuickAction.DND -> Unit
    }
}

/** Som: com o acesso ao não perturbe já liberado, troca tocar → vibrar → silencioso; sem ele, abre o painel de volume. */
private fun cycleSound(context: Context) {
    val nm = context.getSystemService(NotificationManager::class.java)
    val audio = context.getSystemService(AudioManager::class.java)
    if (!nm.isNotificationPolicyAccessGranted) {
        context.startPanel(Settings.Panel.ACTION_VOLUME)
        return
    }
    val (next, name) = when (audio.ringerMode) {
        AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE to "Vibrar"
        AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT to "Silencioso"
        else -> AudioManager.RINGER_MODE_NORMAL to "Tocar"
    }
    runCatching { audio.ringerMode = next }
        .onSuccess { Toast.makeText(context, name, Toast.LENGTH_SHORT).show() }
        .onFailure { context.startPanel(Settings.Panel.ACTION_VOLUME) }
}

private fun toggleDnd(context: Context, nm: NotificationManager, dnd: Boolean, scope: kotlinx.coroutines.CoroutineScope) {
    if (nm.isNotificationPolicyAccessGranted) {
        val next = if (dnd) NotificationManager.INTERRUPTION_FILTER_ALL else NotificationManager.INTERRUPTION_FILTER_PRIORITY
        nm.setInterruptionFilter(next)
        // desde o Android 15 o app só controla a própria regra: o que veio da cortina ou de um agendamento segue ligado
        if (dnd) scope.launch {
            kotlinx.coroutines.delay(600)
            if (nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL) {
                Toast.makeText(context, "Esse não perturbe veio de fora: desligue pela cortina", Toast.LENGTH_LONG).show()
            }
        }
    } else {
        Toast.makeText(context, "Libere o acesso ao não perturbe para o menu-launcher", Toast.LENGTH_LONG).show()
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

/** O desenho de cada atalho, no mesmo traço dos outros ícones. */
fun DrawScope.drawQuickAction(a: QuickAction, c: Color) {
    when (a) {
        QuickAction.TORCH -> flashlight(c)
        QuickAction.WIFI -> wifi(c)
        QuickAction.INTERNET -> globe(c)
        QuickAction.DND -> moon(c)
        QuickAction.BLUETOOTH -> bluetooth(c)
        QuickAction.SOUND -> speaker(c)
        QuickAction.ALARM -> alarm(c)
        QuickAction.TIMER -> hourglass(c)
        QuickAction.CALCULATOR -> calculator(c)
        QuickAction.CAMERA -> camera(c)
        QuickAction.FOCUS -> target(c)
        QuickAction.LOCK -> padlock(c)
    }
}

private fun Context.startPanel(action: String) {
    runCatching { startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun QuickButton(color: Color, size: androidx.compose.ui.unit.Dp, active: Boolean, label: String, onClick: () -> Unit, icon: DrawScope.(Color) -> Unit) {
    // segue o estilo dos ícones dos apps: contorno (cartão discreto), bloco a ~14% ou bloco cheio
    val style = com.brendon978.menulauncher.ui.LocalIconStyle.current
    val solid = active || style == com.brendon978.menulauncher.settings.IconStyle.SOLID
    val bg = when {
        solid -> color
        style == com.brendon978.menulauncher.settings.IconStyle.TILE -> color.copy(alpha = .14f)
        else -> Surfaces.card.copy(alpha = .55f)
    }
    val border = when {
        solid -> color
        style == com.brendon978.menulauncher.settings.IconStyle.TILE -> color.copy(alpha = .22f)
        else -> color.copy(alpha = .22f)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(Shapes.s)
            .background(bg)
            .border(1.dp, border, Shapes.s)
            .clickable(onClickLabel = label, onClick = onClick),
    ) {
        Canvas(Modifier.size(size * .45f)) { icon(if (solid) Ink.onAccent else color) }
    }
}

private fun DrawScope.st() = Stroke(size.width * .09f, cap = StrokeCap.Round, join = StrokeJoin.Round)

internal fun DrawScope.flashlight(c: Color) {
    val w = size.width
    drawPath(Path().apply { moveTo(w * .3f, w * .08f); lineTo(w * .7f, w * .08f); lineTo(w * .62f, w * .38f); lineTo(w * .38f, w * .38f); close() }, c, style = st())
    drawRoundRect(c, Offset(w * .38f, w * .38f), Size(w * .24f, w * .56f), androidx.compose.ui.geometry.CornerRadius(w * .05f), style = st())
    drawLine(c, Offset(w * .5f, w * .52f), Offset(w * .5f, w * .64f), size.width * .09f, StrokeCap.Round)
}

private fun DrawScope.wifi(c: Color) {
    val w = size.width
    for ((i, r) in listOf(.46f, .32f, .18f).withIndex()) {
        drawArc(c, 225f, 90f, false, Offset(w * .5f - w * r, w * .82f - w * r), Size(w * r * 2, w * r * 2), style = st())
        if (i == 2) drawCircle(c, w * .06f, Offset(w * .5f, w * .82f))
    }
}

private fun DrawScope.globe(c: Color) {
    val w = size.width
    drawCircle(c, w * .44f, Offset(w / 2, w / 2), style = st())
    drawOval(c, Offset(w * .3f, w * .06f), Size(w * .4f, w * .88f), style = st())
    drawLine(c, Offset(w * .06f, w / 2), Offset(w * .94f, w / 2), size.width * .09f, StrokeCap.Round)
}

private fun DrawScope.moon(c: Color) {
    val w = size.width
    drawPath(Path().apply {
        moveTo(w * .62f, w * .08f)
        cubicTo(w * .2f, w * .1f, w * .02f, w * .62f, w * .4f, w * .88f)
        cubicTo(w * .66f, w * 1.04f, w * .94f, w * .82f, w * .94f, w * .64f)
        cubicTo(w * .66f, w * .76f, w * .4f, w * .46f, w * .62f, w * .08f)
        close()
    }, c, style = st())
}

internal class Torch(val on: Boolean, val toggle: () -> Unit)

/** Lanterna: liga e desliga pela câmera com flash; acompanha se outro app mexer. */
@Composable
internal fun rememberTorch(): Torch {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(CameraManager::class.java) }
    val id = remember {
        runCatching { cm.cameraIdList.firstOrNull { cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true } }.getOrNull()
    }
    var on by remember { mutableStateOf(false) }
    DisposableEffect(cm, id) {
        val cb = object : CameraManager.TorchCallback() {
            override fun onTorchModeChanged(cameraId: String, enabled: Boolean) { if (cameraId == id) on = enabled }
        }
        cm.registerTorchCallback(cb, Handler(Looper.getMainLooper()))
        onDispose { cm.unregisterTorchCallback(cb) }
    }
    return Torch(on) { id?.let { runCatching { cm.setTorchMode(it, !on) } } }
}

private fun DrawScope.bluetooth(c: Color) {
    val w = size.width
    drawPath(Path().apply {
        moveTo(w * .26f, w * .3f); lineTo(w * .72f, w * .7f); lineTo(w * .5f, w * .92f); lineTo(w * .5f, w * .08f)
        lineTo(w * .72f, w * .3f); lineTo(w * .26f, w * .7f)
    }, c, style = st())
}

private fun DrawScope.speaker(c: Color) {
    val w = size.width
    drawPath(Path().apply {
        moveTo(w * .08f, w * .38f); lineTo(w * .28f, w * .38f); lineTo(w * .52f, w * .14f); lineTo(w * .52f, w * .86f)
        lineTo(w * .28f, w * .62f); lineTo(w * .08f, w * .62f); close()
    }, c, style = st())
    drawArc(c, -50f, 100f, false, Offset(w * .5f, w * .3f), Size(w * .3f, w * .4f), style = st())
    drawArc(c, -55f, 110f, false, Offset(w * .5f, w * .14f), Size(w * .46f, w * .72f), style = st())
}

private fun DrawScope.alarm(c: Color) {
    val w = size.width
    drawCircle(c, w * .36f, Offset(w * .5f, w * .56f), style = st())
    drawPath(Path().apply { moveTo(w * .5f, w * .36f); lineTo(w * .5f, w * .56f); lineTo(w * .64f, w * .66f) }, c, style = st())
    drawLine(c, Offset(w * .1f, w * .22f), Offset(w * .26f, w * .08f), w * .09f, StrokeCap.Round)
    drawLine(c, Offset(w * .9f, w * .22f), Offset(w * .74f, w * .08f), w * .09f, StrokeCap.Round)
}

private fun DrawScope.hourglass(c: Color) {
    val w = size.width
    drawLine(c, Offset(w * .2f, w * .08f), Offset(w * .8f, w * .08f), w * .09f, StrokeCap.Round)
    drawLine(c, Offset(w * .2f, w * .92f), Offset(w * .8f, w * .92f), w * .09f, StrokeCap.Round)
    drawPath(Path().apply {
        moveTo(w * .28f, w * .08f); lineTo(w * .72f, w * .08f); lineTo(w * .5f, w * .5f); lineTo(w * .72f, w * .92f)
        lineTo(w * .28f, w * .92f); lineTo(w * .5f, w * .5f); close()
    }, c, style = st())
}

private fun DrawScope.calculator(c: Color) {
    val w = size.width
    drawRoundRect(c, Offset(w * .16f, w * .06f), Size(w * .68f, w * .88f), androidx.compose.ui.geometry.CornerRadius(w * .12f), style = st())
    drawLine(c, Offset(w * .32f, w * .28f), Offset(w * .68f, w * .28f), w * .09f, StrokeCap.Round)
    for (r in 0 until 2) for (k in 0 until 2) drawCircle(c, w * .055f, Offset(w * (.36f + k * .28f), w * (.52f + r * .2f)))
}

private fun DrawScope.camera(c: Color) {
    val w = size.width
    drawPath(Path().apply {
        moveTo(w * .06f, w * .3f); lineTo(w * .3f, w * .3f); lineTo(w * .38f, w * .18f); lineTo(w * .62f, w * .18f)
        lineTo(w * .7f, w * .3f); lineTo(w * .94f, w * .3f); lineTo(w * .94f, w * .84f); lineTo(w * .06f, w * .84f); close()
    }, c, style = st())
    drawCircle(c, w * .16f, Offset(w * .5f, w * .56f), style = st())
}

private fun DrawScope.target(c: Color) {
    val w = size.width
    drawCircle(c, w * .42f, Offset(w / 2, w / 2), style = st())
    drawCircle(c, w * .22f, Offset(w / 2, w / 2), style = st())
    drawCircle(c, w * .06f, Offset(w / 2, w / 2))
}

private fun DrawScope.padlock(c: Color) {
    val w = size.width
    drawRoundRect(c, Offset(w * .16f, w * .44f), Size(w * .68f, w * .48f), androidx.compose.ui.geometry.CornerRadius(w * .1f), style = st())
    drawArc(c, 180f, 180f, false, Offset(w * .3f, w * .1f), Size(w * .4f, w * .62f), style = st())
    drawLine(c, Offset(w * .3f, w * .41f), Offset(w * .3f, w * .44f), w * .09f, StrokeCap.Round)
    drawLine(c, Offset(w * .7f, w * .41f), Offset(w * .7f, w * .44f), w * .09f, StrokeCap.Round)
    drawCircle(c, w * .06f, Offset(w * .5f, w * .66f))
}
