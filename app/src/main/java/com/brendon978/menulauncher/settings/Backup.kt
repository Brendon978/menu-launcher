package com.brendon978.menulauncher.settings

import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.pet.GlitchLookCodec
import com.brendon978.menulauncher.pet.GlitchTraitsCodec
import com.brendon978.menulauncher.pet.focusMinutesOrDefault
import com.brendon978.menulauncher.pet.glitchName
import com.brendon978.menulauncher.wallpaper.WallpaperInterval
import java.io.StringReader
import java.io.StringWriter
import java.util.Properties

/**
 * Backup dos ajustes num arquivo de texto (formato .properties), para trocar de celular ou mandar pro amigo.
 * A memória do Glitch vai junto em chaves "glitch.*" (ver [encode] e GlitchBackup).
 */
object Backup {
    private const val HEADER = "menu-launcher-backup"
    private const val SEP = "\t"

    fun encode(s: LauncherSettings, extra: Map<String, String> = emptyMap()): String {
        val p = Properties()
        p[HEADER] = "1"
        p["mode"] = s.mode.name
        p["favorites"] = s.favorites.joinToString("\n") { it.encode() }
        p["strokeColor"] = s.strokeColor.toString()
        p["strokeAuto"] = s.strokeAuto.name
        p["strokeDay"] = s.strokeDay.toString()
        p["strokeNight"] = s.strokeNight.toString()
        p["iconOverrides"] = s.iconOverrides.entries.joinToString("\n") { "${it.key.encode()}$SEP${it.value}" }
        p["showMusic"] = s.showMusic.toString()
        p["firstRunDone"] = s.firstRunDone.toString()
        s.aiPackage?.let { p["aiPackage"] = it }
        s.aiActivity?.let { p["aiActivity"] = it }
        p["aiX"] = s.aiX.toString()
        p["aiY"] = s.aiY.toString()
        p["showPet"] = s.showPet.toString()
        p["glitchAccessory"] = s.glitchAccessory
        p["customLabels"] = s.customLabels.entries.joinToString("\n") { "${it.key.encode()}$SEP${it.value}" }
        p["hiddenApps"] = s.hiddenApps.joinToString("\n") { it.encode() }
        p["folders"] = s.folders.entries.joinToString("\n") { (name, keys) -> name + SEP + keys.joinToString(",") { it.encode() } }
        p["gestureDown"] = s.gestureDown.encode()
        p["gestureUp"] = s.gestureUp.encode()
        s.gestureDoubleTap?.let { p["gestureDoubleTap"] = it.encode() }
        p["showMostUsed"] = s.showMostUsed.toString()
        p["usage"] = s.usage.entries.joinToString("\n") { "${it.key.encode()}$SEP${it.value}" }
        p["swipeAppActions"] = s.swipeAppActions.toString()
        p["showQuickActions"] = s.showQuickActions.toString()
        p["showNote"] = s.showNote.toString()
        p["noteText"] = s.noteText
        p["showScreenTime"] = s.showScreenTime.toString()
        p["showContacts"] = s.showContacts.toString()
        p["contactShortcuts"] = ContactOps.encode(s.contactShortcuts)
        p["showNextEvent"] = s.showNextEvent.toString()
        p["timeProfiles"] = s.timeProfiles.toString()
        p["profileFavorites"] = s.profileFavorites.entries.joinToString("\n") { (name, keys) -> name + SEP + keys.joinToString(",") { it.encode() } }
        p["searchContacts"] = s.searchContacts.toString()
        p["glitchComments"] = s.glitchComments.toString()
        p["glitchMischief"] = s.glitchMischief.toString()
        p["birthday"] = s.birthday
        p["weatherCity"] = s.weatherCity
        p["wallpaperFolder"] = s.wallpaperFolder
        p["wallpaperInterval"] = s.wallpaperInterval.name
        p["wallpaperLastChange"] = s.wallpaperLastChange.toString()
        p["wallpaperLastImage"] = s.wallpaperLastImage
        p["glitchBuddy"] = s.glitchBuddy
        s.clockStyle?.let { p["clockStyle"] = it.name }
        p["panelSide"] = s.panelSide.name
        p["panelOpacity"] = s.panelOpacity.toString()
        p["focusMinutes"] = s.focusMinutes.toString()
        p["focusAllowed"] = s.focusAllowed.joinToString("\n") { it.encode() }
        p["iconStyle"] = s.iconStyle.name
        s.clockFont?.let { p["clockFont"] = it.name }
        s.appFont?.let { p["appFont"] = it.name }
        s.clockAlignH?.let { p["clockAlignH"] = it.name }
        s.clockAlignV?.let { p["clockAlignV"] = it.name }
        p["alphabetAutoHide"] = s.alphabetAutoHide.toString()
        p["quickActions"] = QuickActionsOps.encode(s.quickActions)
        p["glitchName"] = s.glitchName
        p["glitchLook"] = GlitchLookCodec.encode(s.glitchLook)
        p["glitchTraits"] = GlitchTraitsCodec.encode(s.glitchTraits)
        extra.forEach { (k, v) -> p[k] = v }
        return StringWriter().also { p.store(it, "menu-launcher") }.toString()
    }

    /** null se não for um backup do menu-launcher. */
    fun decode(text: String): LauncherSettings? = load(text)?.let { p ->
        val d = LauncherSettings()
        fun lines(k: String) = p.getProperty(k).orEmpty().split("\n").filter { it.isNotBlank() }
        fun pairs(k: String) = lines(k).mapNotNull { l ->
            val i = l.indexOf(SEP)
            if (i < 0) null else AppKey.decode(l.substring(0, i))?.let { it to l.substring(i + 1) }
        }.toMap()
        LauncherSettings(
            mode = runCatching { HomeMode.valueOf(p.getProperty("mode")) }.getOrDefault(d.mode),
            favorites = lines("favorites").mapNotNull { AppKey.decode(it) },
            strokeColor = p.getProperty("strokeColor")?.toIntOrNull() ?: d.strokeColor,
            strokeAuto = runCatching { StrokeAuto.valueOf(p.getProperty("strokeAuto")) }.getOrDefault(d.strokeAuto),
            strokeDay = p.getProperty("strokeDay")?.toIntOrNull() ?: d.strokeDay,
            strokeNight = p.getProperty("strokeNight")?.toIntOrNull() ?: d.strokeNight,
            iconOverrides = pairs("iconOverrides"),
            showMusic = p.getProperty("showMusic")?.toBooleanStrictOrNull() ?: d.showMusic,
            firstRunDone = p.getProperty("firstRunDone")?.toBooleanStrictOrNull() ?: d.firstRunDone,
            aiPackage = p.getProperty("aiPackage"),
            aiActivity = p.getProperty("aiActivity"),
            aiX = p.getProperty("aiX")?.toFloatOrNull() ?: d.aiX,
            aiY = p.getProperty("aiY")?.toFloatOrNull() ?: d.aiY,
            showPet = p.getProperty("showPet")?.toBooleanStrictOrNull() ?: d.showPet,
            glitchAccessory = p.getProperty("glitchAccessory") ?: d.glitchAccessory,
            customLabels = pairs("customLabels"),
            hiddenApps = lines("hiddenApps").mapNotNull { AppKey.decode(it) }.toSet(),
            folders = lines("folders").mapNotNull { l ->
                val i = l.indexOf(SEP)
                if (i <= 0) null else l.substring(0, i) to l.substring(i + 1).split(",").mapNotNull { AppKey.decode(it) }
            }.toMap(),
            gestureDown = GestureChoice.decode(p.getProperty("gestureDown")) ?: d.gestureDown,
            gestureUp = GestureChoice.decode(p.getProperty("gestureUp")) ?: d.gestureUp,
            gestureDoubleTap = GestureChoice.decode(p.getProperty("gestureDoubleTap")),
            showMostUsed = p.getProperty("showMostUsed")?.toBooleanStrictOrNull() ?: d.showMostUsed,
            usage = pairs("usage").mapNotNull { (k, v) -> v.toFloatOrNull()?.let { k to it } }.toMap(),
            swipeAppActions = p.getProperty("swipeAppActions")?.toBooleanStrictOrNull() ?: d.swipeAppActions,
            showQuickActions = p.getProperty("showQuickActions")?.toBooleanStrictOrNull() ?: d.showQuickActions,
            showNote = p.getProperty("showNote")?.toBooleanStrictOrNull() ?: d.showNote,
            noteText = p.getProperty("noteText") ?: d.noteText,
            showScreenTime = p.getProperty("showScreenTime")?.toBooleanStrictOrNull() ?: d.showScreenTime,
            showContacts = p.getProperty("showContacts")?.toBooleanStrictOrNull() ?: d.showContacts,
            contactShortcuts = ContactOps.decode(p.getProperty("contactShortcuts")),
            showNextEvent = p.getProperty("showNextEvent")?.toBooleanStrictOrNull() ?: d.showNextEvent,
            timeProfiles = p.getProperty("timeProfiles")?.toBooleanStrictOrNull() ?: d.timeProfiles,
            profileFavorites = lines("profileFavorites").mapNotNull { l ->
                val i = l.indexOf(SEP)
                if (i <= 0) null else l.substring(0, i) to l.substring(i + 1).split(",").mapNotNull { AppKey.decode(it) }
            }.toMap(),
            searchContacts = p.getProperty("searchContacts")?.toBooleanStrictOrNull() ?: d.searchContacts,
            glitchComments = p.getProperty("glitchComments")?.toBooleanStrictOrNull() ?: d.glitchComments,
            glitchMischief = p.getProperty("glitchMischief")?.toBooleanStrictOrNull() ?: d.glitchMischief,
            birthday = p.getProperty("birthday") ?: d.birthday,
            weatherCity = p.getProperty("weatherCity") ?: d.weatherCity,
            wallpaperFolder = p.getProperty("wallpaperFolder") ?: d.wallpaperFolder,
            wallpaperInterval = runCatching { WallpaperInterval.valueOf(p.getProperty("wallpaperInterval")) }.getOrDefault(d.wallpaperInterval),
            wallpaperLastChange = p.getProperty("wallpaperLastChange")?.toLongOrNull() ?: d.wallpaperLastChange,
            wallpaperLastImage = p.getProperty("wallpaperLastImage") ?: d.wallpaperLastImage,
            glitchBuddy = p.getProperty("glitchBuddy") ?: d.glitchBuddy,
            clockStyle = p.getProperty("clockStyle")?.let { runCatching { ClockStyle.valueOf(it) }.getOrNull() },
            panelSide = runCatching { PanelSide.valueOf(p.getProperty("panelSide")) }.getOrDefault(d.panelSide),
            panelOpacity = p.getProperty("panelOpacity")?.toFloatOrNull()?.let { clampPanelOpacity(it) } ?: d.panelOpacity,
            focusMinutes = p.getProperty("focusMinutes")?.toIntOrNull()?.let { focusMinutesOrDefault(it) } ?: d.focusMinutes,
            focusAllowed = lines("focusAllowed").mapNotNull { AppKey.decode(it) }.toSet(),
            iconStyle = runCatching { IconStyle.valueOf(p.getProperty("iconStyle")) }.getOrDefault(d.iconStyle),
            clockFont = p.getProperty("clockFont")?.let { runCatching { LauncherFont.valueOf(it) }.getOrNull() },
            appFont = p.getProperty("appFont")?.let { runCatching { LauncherFont.valueOf(it) }.getOrNull() },
            clockAlignH = p.getProperty("clockAlignH")?.let { runCatching { ClockAlignH.valueOf(it) }.getOrNull() },
            clockAlignV = p.getProperty("clockAlignV")?.let { runCatching { ClockAlignV.valueOf(it) }.getOrNull() },
            alphabetAutoHide = p.getProperty("alphabetAutoHide")?.toBooleanStrictOrNull() ?: d.alphabetAutoHide,
            quickActions = QuickActionsOps.decode(p.getProperty("quickActions")),
            glitchName = p.getProperty("glitchName")?.let { glitchName(it) } ?: d.glitchName,
            glitchLook = GlitchLookCodec.decode(p.getProperty("glitchLook")),
            glitchTraits = GlitchTraitsCodec.decode(p.getProperty("glitchTraits")),
        )
    }

    /** As chaves extras (memória do Glitch), para quem souber ler. */
    fun extras(text: String, prefix: String): Map<String, String> =
        load(text)?.let { p -> p.stringPropertyNames().filter { it.startsWith(prefix) }.associateWith { p.getProperty(it) } }.orEmpty()

    private fun load(text: String): Properties? {
        val p = Properties()
        runCatching { p.load(StringReader(text)) }.getOrElse { return null }
        return if (p.getProperty(HEADER) == "1") p else null
    }
}
