package com.brendon978.menulauncher.system

/**
 * Edita o valor de Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES: componentes "pacote/classe"
 * separados por ':', com a classe às vezes na forma curta (".system.LockService").
 */
object AccessibilityList {
    fun add(current: String?, pkg: String, cls: String): String {
        if (contains(current, pkg, cls)) return current.orEmpty()
        return (entries(current) + "$pkg/$cls").joinToString(":")
    }

    fun remove(current: String?, pkg: String, cls: String): String =
        entries(current).filterNot { matches(it, pkg, cls) }.joinToString(":")

    fun contains(current: String?, pkg: String, cls: String): Boolean = entries(current).any { matches(it, pkg, cls) }

    private fun entries(current: String?) = current.orEmpty().split(':').filter { it.isNotBlank() }

    private fun matches(entry: String, pkg: String, cls: String): Boolean {
        val p = entry.substringBefore('/')
        val c = entry.substringAfter('/', "")
        return p == pkg && (if (c.startsWith(".")) p + c else c) == cls
    }
}
