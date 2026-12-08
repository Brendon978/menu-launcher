package com.brendon978.menulauncher.home

import android.content.Intent
import android.provider.AlarmClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.pet.petObstacle
import com.brendon978.menulauncher.settings.ClockStyle
import com.brendon978.menulauncher.settings.ClockAlignH
import com.brendon978.menulauncher.settings.ClockAlignV
import com.brendon978.menulauncher.home.clock.ClockFace
import com.brendon978.menulauncher.home.clock.ClockSize
import com.brendon978.menulauncher.home.clock.ClockTime
import com.brendon978.menulauncher.ui.family
import androidx.compose.foundation.layout.padding
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

/** Relógio e data no topo: só para olhar (tocar no relógio abre os alarmes). */
@Composable
fun TopInfo(
    color: Color,
    modifier: Modifier = Modifier,
    showNextEvent: Boolean = false,
    screenTime: String? = null,
    style: ClockStyle = ClockStyle.CLASSIC,
    /** Para onde o bloco encosta (a data e o resto acompanham o relógio). */
    align: ClockAlignH = ClockAlignH.START,
) {
    val now = rememberNow()
    val date = remember(now) { SimpleDateFormat("EEE, d 'de' MMMM", PT_BR).format(Date(now)) }
    Column(modifier, horizontalAlignment = align.horizontal) {
        ClockText(now, style, color, modifier = Modifier.clockGestures(), align = align)
        // a data acompanha a fonte do relógio quando ela serve para texto (pixel do Arcade, serifa do Papel)
        val dateFont = com.brendon978.menulauncher.ui.LocalClockFont.current?.takeIf { it.text }
        Text(
            date,
            color = color.copy(alpha = 0.7f),
            fontSize = if (dateFont == com.brendon978.menulauncher.settings.LauncherFont.PRESS_START) 10.sp else 13.sp,
            fontFamily = dateFont?.let { it.family },
            modifier = Modifier.padding(top = 4.dp),
        )
        screenTime?.let { Text(it, color = color.copy(alpha = 0.55f), fontSize = 12.sp, modifier = Modifier.petObstacle("tempo-tela")) }
        if (showNextEvent) NextEventLine(now, color)
    }
}

/** A hora atual, trocada na virada de cada minuto. */
@Composable
fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000 - now % 60_000)
        }
    }
    return now
}

/** Tocar abre os alarmes; a travessura do Glitch entorta o relógio até você cutucar ele. */
fun Modifier.clockGestures(): Modifier = composed {
    val context = LocalContext.current
    val clockTilt by androidx.compose.animation.core.animateFloatAsState(
        if (com.brendon978.menulauncher.pet.GlitchMischief.current.value == com.brendon978.menulauncher.pet.Mischief.CLOCK) -8f else 0f,
        com.brendon978.menulauncher.ui.Motion.spring(),
        label = "relogio",
    )
    graphicsLayer { rotationZ = clockTilt }.clickable(remember { MutableInteractionSource() }, indication = null) {
        runCatching {
            context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

/** O relógio no estilo escolhido; [big] é a versão maior e centralizada (Minimal), [stacked] põe o minuto embaixo da hora (Painel). */
@Composable
fun ClockText(
    now: Long,
    style: ClockStyle,
    color: Color,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    stacked: Boolean = false,
    align: ClockAlignH = if (big) ClockAlignH.CENTER else ClockAlignH.START,
) {
    ClockFace(
        rememberClockTime(now), style, color,
        size = if (big) ClockSize.big else ClockSize.home,
        modifier = modifier, stacked = stacked, animate = rememberAnimationsOn(now),
        textAlign = when (align) {
            ClockAlignH.START -> androidx.compose.ui.text.style.TextAlign.Start
            ClockAlignH.CENTER -> androidx.compose.ui.text.style.TextAlign.Center
            ClockAlignH.END -> androidx.compose.ui.text.style.TextAlign.End
        },
    )
}

/** O alinhamento de coluna que corresponde à posição escolhida. */
val ClockAlignH.horizontal: Alignment.Horizontal
    get() = when (this) {
        ClockAlignH.START -> Alignment.Start
        ClockAlignH.CENTER -> Alignment.CenterHorizontally
        ClockAlignH.END -> Alignment.End
    }

/** Topo do bloco do relógio, animado com a mola padrão: mudar a posição desliza em vez de saltar. */
@Composable
fun rememberClockTop(v: ClockAlignV, available: Dp, block: Dp, base: Dp, maxBottom: Dp): Dp {
    val target = com.brendon978.menulauncher.settings.clockBlockTop(v, available.value, block.value, base.value, maxBottom.value).dp
    val top by androidx.compose.animation.core.animateDpAsState(target, com.brendon978.menulauncher.ui.Motion.spring(), label = "relogio-topo")
    return top
}

/** Hora e minuto de [now], com o 24 h do sistema. */
@Composable
fun rememberClockTime(now: Long): ClockTime {
    val context = LocalContext.current
    val is24h = android.text.format.DateFormat.is24HourFormat(context)
    return remember(now, is24h) {
        val c = java.util.Calendar.getInstance().apply { timeInMillis = now }
        ClockTime(c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE), is24h)
    }
}

/** Próximo compromisso, relido a cada minuto (fora da thread principal). */
@Composable
fun NextEventLine(now: Long, color: Color, maxWidth: Dp = 200.dp, style: TextStyle = TextStyle(fontSize = 13.sp), prefix: String = "") {
    val context = LocalContext.current
    val event by androidx.compose.runtime.produceState<String?>(null, now / 60_000) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { queryNextEvent(context) }
    }
    event?.let {
        Text(
            prefix + it, color = color.copy(alpha = 0.85f), style = style.copy(shadow = style.shadow ?: androidx.compose.material3.LocalTextStyle.current.shadow), maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = maxWidth),
        )
    }
}
