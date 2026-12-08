package com.brendon978.menulauncher.settings

import com.brendon978.menulauncher.apps.AppKey

object FavoritesOps {
    fun toggle(favs: List<AppKey>, key: AppKey): List<AppKey> =
        if (key in favs) favs - key else favs + key

    fun move(favs: List<AppKey>, from: Int, to: Int): List<AppKey> {
        if (from !in favs.indices || to !in favs.indices) return favs
        return favs.toMutableList().apply { add(to, removeAt(from)) }
    }

    /**
     * Seleção de vários apps de uma vez: quem já estava e continua marcado fica no mesmo lugar,
     * quem foi desmarcado sai, e os novos entram no fim, na ordem em que foram marcados.
     */
    fun applySelection(current: List<AppKey>, picked: List<AppKey>): List<AppKey> {
        val keep = picked.toSet()
        val kept = current.filter { it in keep }
        return (kept + picked.filter { it !in kept }).distinct()
    }

    fun prune(s: LauncherSettings, installed: Set<AppKey>): LauncherSettings {
        val favs = s.favorites.filter { it in installed }
        val overrides = s.iconOverrides.filterKeys { it in installed }
        val labels = s.customLabels.filterKeys { it in installed }
        val hidden = s.hiddenApps.filter { it in installed }.toSet()
        val folders = s.folders.mapValues { (_, v) -> v.filter { it in installed } }.filterValues { it.isNotEmpty() }
        val usage = s.usage.filterKeys { it in installed }
        val profiles = s.profileFavorites.mapValues { (_, v) -> v.filter { it in installed } }
        return if (favs == s.favorites && overrides == s.iconOverrides && labels == s.customLabels && hidden == s.hiddenApps && folders == s.folders && usage == s.usage && profiles == s.profileFavorites) s
        else s.copy(favorites = favs, iconOverrides = overrides, customLabels = labels, hiddenApps = hidden, folders = folders, usage = usage, profileFavorites = profiles)
    }
}
