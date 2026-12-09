package com.brendon978.menulauncher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Acessibilidade: o Nubank bloqueou a conta do Brendon com ela ligada, e por isso ela tinha saído.
 * O dono decidiu (08/12/2026) trazer de volta só para "bloquear a tela" nos gestos, opcional e desligada
 * por padrão: um serviço mínimo, que não recebe eventos nem lê a tela. Este teste segura esse mínimo.
 * Em 09/12/2026 o Nubank voltou a fechar com ele ligado: com WRITE_SECURE_SETTINGS o launcher liga o
 * serviço só no instante do bloqueio (LockToggle).
 */
class ManifestTest {
    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Test fun soOServicoDeBloqueioUsaAcessibilidade() {
        assertEquals(1, Regex("BIND_ACCESSIBILITY_SERVICE").findAll(manifest).count())
        val service = Regex("<service[^>]*BIND_ACCESSIBILITY_SERVICE[^>]*>", RegexOption.DOT_MATCHES_ALL).find(manifest)?.value.orEmpty()
        assertTrue(service.contains("android:name=\".system.LockService\""))
        assertTrue(service.contains("android:exported=\"false\""))
        assertTrue(manifest.contains("@xml/lock_service"))
    }

    @Test fun servicoNaoLeATelaNemRecebeEventos() {
        val xml = File("src/main/res/xml/lock_service.xml").readText()
        assertFalse(xml.contains("canRetrieveWindowContent"))
        assertFalse(xml.contains("accessibilityEventTypes"))
        assertFalse(xml.contains("accessibilityFlags"))
        assertFalse(xml.contains("canPerformGestures"))
        assertFalse(xml.contains("canRequestFilterKeyEvents"))
    }

    @Test fun podeLigarEDesligarOServicoSozinho() {
        assertTrue(manifest.contains("android.permission.WRITE_SECURE_SETTINGS"))
    }

    @Test fun semSobreposicao() {
        assertFalse(manifest.contains("SYSTEM_ALERT_WINDOW"))
    }
}
