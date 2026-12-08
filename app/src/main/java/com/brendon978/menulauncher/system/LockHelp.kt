package com.brendon978.menulauncher.system

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.brendon978.menulauncher.ui.ActionRow
import com.brendon978.menulauncher.ui.Glyph
import com.brendon978.menulauncher.ui.Ink
import com.brendon978.menulauncher.ui.Shapes
import com.brendon978.menulauncher.ui.SheetGroup
import com.brendon978.menulauncher.ui.SheetHandle
import com.brendon978.menulauncher.ui.SheetHeader
import com.brendon978.menulauncher.ui.Space
import com.brendon978.menulauncher.ui.Surfaces
import com.brendon978.menulauncher.ui.Type
import com.brendon978.menulauncher.ui.themed

/** Texto do aviso, o mesmo na folha e na escolha do gesto. */
const val LOCK_WARNING = "Precisa ligar o menu-launcher em Acessibilidade. Alguns apps de banco (ex.: Nubank) bloqueiam o uso com acessibilidade ligada."

/** Folha que aparece quando "Bloquear tela" roda sem o serviço ligado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockHelpSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Surfaces.card,
        shape = Shapes.sheet,
        dragHandle = { SheetHandle() },
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = Space.l)) {
            SheetHeader("Bloquear tela", subtitle = "Falta ligar a acessibilidade")
            Text(
                "Para bloquear a tela com um gesto, o Android exige um serviço de acessibilidade. O do menu-launcher só bloqueia a tela: não lê nada nem recebe eventos.",
                style = Type.body.themed(), color = Ink.primary,
                modifier = Modifier.padding(horizontal = Space.xl, vertical = Space.s),
            )
            Text(LOCK_WARNING, style = Type.caption.themed(), color = Ink.secondary, modifier = Modifier.padding(horizontal = Space.xl))
            Spacer(Modifier.height(Space.l))
            SheetGroup {
                ActionRow("Abrir Acessibilidade", Glyph.GEAR) {
                    onDismiss()
                    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
                ActionRow("Agora não", Glyph.EYE_OFF) { onDismiss() }
            }
        }
    }
}
