package com.brendon978.menulauncher.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lista "enabled_accessibility_services" do Android: componentes separados por ':'. */
class AccessibilityListTest {
    private val pkg = "com.brendon978.menulauncher"
    private val cls = "com.brendon978.menulauncher.system.LockService"
    private val other = "com.outro/com.outro.Servico"

    @Test fun ligaNumaListaVazia() {
        assertEquals("$pkg/$cls", AccessibilityList.add(null, pkg, cls))
        assertEquals("$pkg/$cls", AccessibilityList.add("", pkg, cls))
    }

    @Test fun ligaSemApagarOsOutros() {
        assertEquals("$other:$pkg/$cls", AccessibilityList.add(other, pkg, cls))
    }

    @Test fun naoDuplicaQuemJaEstaNaFormaCurta() {
        assertEquals("$pkg/.system.LockService", AccessibilityList.add("$pkg/.system.LockService", pkg, cls))
    }

    @Test fun desligaNasDuasFormasEMantemOsOutros() {
        assertEquals(other, AccessibilityList.remove("$pkg/$cls:$other", pkg, cls))
        assertEquals(other, AccessibilityList.remove("$other:$pkg/.system.LockService", pkg, cls))
        assertEquals("", AccessibilityList.remove("$pkg/$cls", pkg, cls))
        assertEquals("", AccessibilityList.remove(null, pkg, cls))
    }

    @Test fun reconheceSeEstaLigado() {
        assertTrue(AccessibilityList.contains("$other:$pkg/.system.LockService", pkg, cls))
        assertFalse(AccessibilityList.contains(other, pkg, cls))
        assertFalse(AccessibilityList.contains(null, pkg, cls))
    }
}
