package com.brendon978.menulauncher.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.icons.IconRenderer
import com.brendon978.menulauncher.pet.petArea
import com.brendon978.menulauncher.pet.petObstacle
import com.brendon978.menulauncher.settings.ClockStyle
import com.brendon978.menulauncher.settings.LauncherSettings
import com.brendon978.menulauncher.settings.consoleName
import java.text.SimpleDateFormat
import java.util.Date

private val MONO = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 15.sp, shadow = SOFT_TEXT_SHADOW)

/**
 * Console: tela de terminal, tudo em fonte mono e na cor do traço.
 * Cabeçalho com `date`, favoritos como `> nome-do-app` e um prompt com cursor piscando que abre a busca.
 */
@Composable
fun ConsoleMode(
    apps: List<AppEntry>,
    settings: LauncherSettings,
    strokeColor: Int,
    renderer: IconRenderer,
    resetSignal: Int,
    screenTime: String?,
    onLaunch: (AppEntry) -> Unit,
    onAppLongPress: (AppEntry) -> Unit,
    onSearch: () -> Unit,
    onNoteChange: (String) -> Unit,
    musicSlotTop: @Composable () -> Unit,
    musicSlotBottom: @Composable () -> Unit,
) {
    val color = Color(strokeColor)
    val dim = color.copy(alpha = .55f)
    val lists = rememberHomeLists(apps, settings)
    val now = rememberNow()
    WithSoftShadow {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        var topHeight by remember { mutableIntStateOf(0) }
        val topDp = with(LocalDensity.current) { topHeight.toDp() }
        val listMax = minOf(maxHeight * 0.55f, (maxHeight - topDp - 24.dp).coerceAtLeast(140.dp))
        Column(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = 22.dp, end = 22.dp, top = 28.dp)
                .onSizeChanged { topHeight = it.height }
                .petObstacle("top"),
        ) {
            PromptLine("date", dim, color)
            ClockText(now, ClockStyle.MONO, color, modifier = Modifier.clockGestures().padding(top = 4.dp))
            val date = remember(now) { SimpleDateFormat("EEE dd MMM yyyy", PT_BR).format(Date(now)).replace(".", "").lowercase(PT_BR) }
            Text(date, color = dim, style = MONO.copy(fontSize = 13.sp))
            screenTime?.let { Text("# tela hoje: $it", color = dim, style = MONO.copy(fontSize = 12.sp), modifier = Modifier.petObstacle("tempo-tela")) }
            if (settings.showNextEvent) NextEventLine(now, color, maxWidth = 320.dp, style = MONO.copy(fontSize = 12.sp), prefix = "# agenda: ")
            if (settings.showQuickActions) QuickActions(color, settings.quickActions)
            TopExtras(settings, color, onNoteChange)
            Box(Modifier.padding(top = 6.dp)) { musicSlotTop() }
        }

        Column(
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .heightIn(max = listMax)
                .padding(start = 22.dp, end = 22.dp, bottom = 10.dp)
                // a coluna é só referência (ele senta em cima); obstáculo é cada linha escrita, justa
                .petArea("list"),
        ) {
            if (lists.mostUsed.isNotEmpty()) {
                PromptLine("top -n 5", dim, color, Modifier.petObstacle("prompt-top"))
                Text(
                    lists.mostUsed.joinToString("  ") { consoleName(it.label) },
                    color = dim, style = MONO.copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 10.dp).petObstacle("mais-usados"),
                )
            }
            PromptLine("ls ~/favoritos", dim, color, Modifier.petObstacle("prompt-ls"))
            LazyColumn(Modifier.weight(1f, fill = false)) {
                itemsIndexed(lists.favorites, key = { _, it -> it.key.encode() }) { i, entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .cascadeIn(i, resetSignal)
                            .appClick(entry, onLaunch, onAppLongPress),
                    ) {
                        Row(Modifier.weight(1f, fill = false).petObstacle("app:${entry.key.encode()}")) {
                            Text("> ", color = dim, style = MONO.copy(fontSize = 17.sp))
                            Text(consoleName(entry.label), color = color, style = MONO.copy(fontSize = 17.sp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                item(key = "adicionar") { AddFavoritesLine(color, text = "+ adicionar", style = MONO.copy(fontSize = 15.sp)) }
            }
            Box(Modifier.petObstacle("musica-baixo")) { musicSlotBottom() }
            CursorPrompt(dim, color, onSearch)
        }
    }
    }
}

/** `glitch@menu:~$ comando` */
@Composable
private fun PromptLine(command: String, dim: Color, color: Color, modifier: Modifier = Modifier) {
    Row(modifier) {
        Text("glitch@menu", color = color, style = MONO.copy(fontSize = 13.sp))
        Text(":~$ ", color = dim, style = MONO.copy(fontSize = 13.sp))
        Text(command, color = color.copy(alpha = .85f), style = MONO.copy(fontSize = 13.sp))
    }
}

/** Linha de prompt vazia com o cursor piscando; tocar abre a busca. */
@Composable
private fun CursorPrompt(dim: Color, color: Color, onSearch: () -> Unit) {
    val on = rememberAnimationsOn()
    // lido só no desenho: piscar não recompõe a tela
    val blink: androidx.compose.runtime.State<Float> = if (on) {
        rememberInfiniteTransition(label = "cursor").animateFloat(
            1f, 1f,
            infiniteRepeatable(keyframes { durationMillis = 1_060; 1f at 0; 1f at 529; 0f at 530; 0f at 1_059 }, RepeatMode.Restart),
            label = "piscar",
        )
    } else remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clickable(onClickLabel = "Buscar app", onClick = onSearch)
            .padding(vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.petObstacle("buscar")) {
            Text("glitch@menu", color = color, style = MONO.copy(fontSize = 13.sp))
            Text(":~$ ", color = dim, style = MONO.copy(fontSize = 13.sp))
            Text("buscar ", color = color.copy(alpha = .35f), style = MONO.copy(fontSize = 13.sp))
            Box(Modifier.width(9.dp).height(17.dp).graphicsLayer { alpha = blink.value }.background(color))
        }
    }
}
