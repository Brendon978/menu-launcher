package com.brendon978.menulauncher.music

import androidx.compose.foundation.Image
import android.os.SystemClock
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import com.brendon978.menulauncher.ui.Radius
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Topo: só mostra o que está tocando. Os controles ficam embaixo (MusicControls). */
@Composable
fun MusicCard(state: MusicState, color: Color, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .padding(top = Space.l)
            .fillMaxWidth()
            .clip(Shapes.m)
            .background(Surfaces.card.copy(alpha = .55f))
            .border(1.dp, color.copy(alpha = 0.22f), Shapes.m)
            .songProgressOutline(state, color)
            .padding(Space.m),
    ) {
        val art = remember(state.art) { state.art?.asImageBitmap() }
        if (art != null) {
            Image(art, null, contentScale = ContentScale.Crop, modifier = Modifier.size(40.dp).clip(Shapes.s))
        } else {
            Box(Modifier.size(40.dp).background(color.copy(alpha = .1f), Shapes.s).border(1.dp, color.copy(alpha = 0.22f), Shapes.s))
        }
        Spacer(Modifier.width(Space.m))
        Column {
            Text(state.title, color = color, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(state.artist, state.appLabel).joinToString(" · "),
                color = color.copy(alpha = 0.6f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Contorno de progresso: uma linha vai sendo desenhada em volta da caixa conforme a música passa,
 * começando no meio do topo e andando no sentido do relógio. Fechou a volta, acabou a música.
 */
private fun Modifier.songProgressOutline(state: MusicState, color: Color): Modifier = composed {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    // a linha anda poucos pixels por segundo: 4 vezes por segundo basta (e só com a tela visível)
    LaunchedEffect(state.playing, state.updatedAt) {
        now = SystemClock.elapsedRealtime()
        while (state.playing) {
            withFrameMillis { now = SystemClock.elapsedRealtime() }
            kotlinx.coroutines.delay(250)
        }
    }
    val progress = songProgress(state.positionMs, state.durationMs, state.updatedAt, now, state.speed, state.playing)
    drawWithContent {
        drawContent()
        if (progress == null || progress <= 0f) return@drawWithContent
        val stroke = 2.dp.toPx()
        val r = Radius.m.toPx()
        val inset = stroke / 2
        val w = size.width - stroke
        val h = size.height - stroke
        // caminho da caixa arredondada começando no meio do topo
        val path = Path().apply {
            moveTo(inset + w / 2, inset)
            lineTo(inset + w - r, inset)
            arcTo(Rect(inset + w - 2 * r, inset, inset + w, inset + 2 * r), -90f, 90f, false)
            lineTo(inset + w, inset + h - r)
            arcTo(Rect(inset + w - 2 * r, inset + h - 2 * r, inset + w, inset + h), 0f, 90f, false)
            lineTo(inset + r, inset + h)
            arcTo(Rect(inset, inset + h - 2 * r, inset + 2 * r, inset + h), 90f, 90f, false)
            lineTo(inset, inset + r)
            arcTo(Rect(inset, inset, inset + 2 * r, inset + 2 * r), 180f, 90f, false)
            lineTo(inset + w / 2, inset)
        }
        val measure = PathMeasure().apply { setPath(path, false) }
        val done = Path()
        measure.getSegment(0f, measure.length * progress, done, true)
        drawPath(done, color, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}
