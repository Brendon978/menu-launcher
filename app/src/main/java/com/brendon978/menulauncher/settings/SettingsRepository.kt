package com.brendon978.menulauncher.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.brendon978.menulauncher.apps.AppEntry
import com.brendon978.menulauncher.apps.AppKey
import com.brendon978.menulauncher.pet.GlitchLookCodec
import com.brendon978.menulauncher.pet.GlitchTraitsCodec
import com.brendon978.menulauncher.pet.focusMinutesOrDefault
import com.brendon978.menulauncher.pet.glitchName
import com.brendon978.menulauncher.wallpaper.WallpaperInterval
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "launcher_settings")

class SettingsRepository(private val context: Context) {
    val settings: Flow<LauncherSettings> = context.dataStore.data.map { it.toSettings() }

    suspend fun update(f: (LauncherSettings) -> LauncherSettings) {
        context.dataStore.edit { it.writeSettings(f(it.toSettings())) }
    }

    /** Telefone, Mensagens e Câmera padrão; o que não resolver fica de fora. */
    fun defaultFavorites(installed: List<AppEntry>): List<AppKey> {
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MESSAGING),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE),
        )
        return intents.mapNotNull { intent ->
            val pkg = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
            // perfil principal (menor serial) quando o app também existe na Pasta Segura
            installed.filter { it.key.packageName == pkg }.minByOrNull { it.key.userSerial }?.key
        }.distinct()
    }

}

private const val SEP = '\t'

private object K {
    val mode = stringPreferencesKey("mode")
    val favorites = stringPreferencesKey("favorites")
    val strokeColor = intPreferencesKey("stroke_color")
    val strokeAuto = stringPreferencesKey("stroke_auto")
    val strokeDay = intPreferencesKey("stroke_day")
    val strokeNight = intPreferencesKey("stroke_night")
    val overrides = stringSetPreferencesKey("icon_overrides")
    val showMusic = booleanPreferencesKey("show_music")
    val firstRunDone = booleanPreferencesKey("first_run_done")
    val aiPackage = stringPreferencesKey("ai_package")
    val aiActivity = stringPreferencesKey("ai_activity")
    val aiX = floatPreferencesKey("ai_x")
    val aiY = floatPreferencesKey("ai_y")
    val showPet = booleanPreferencesKey("show_pet")
    val glitchAccessory = stringPreferencesKey("glitch_accessory")
    val labels = stringSetPreferencesKey("custom_labels")
    val hidden = stringSetPreferencesKey("hidden_apps")
    val folders = stringSetPreferencesKey("folders")
    val gestureDown = stringPreferencesKey("gesture_down")
    val gestureUp = stringPreferencesKey("gesture_up")
    val gestureDoubleTap = stringPreferencesKey("gesture_double_tap")
    val usage = stringSetPreferencesKey("usage")
    val showMostUsed = booleanPreferencesKey("show_most_used")
    val swipeAppActions = booleanPreferencesKey("swipe_app_actions")
    val showQuickActions = booleanPreferencesKey("show_quick_actions")
    val showNote = booleanPreferencesKey("show_note")
    val noteText = stringPreferencesKey("note_text")
    val showScreenTime = booleanPreferencesKey("show_screen_time")
    val showContacts = booleanPreferencesKey("show_contacts")
    val contactShortcuts = stringPreferencesKey("contact_shortcuts")
    val showNextEvent = booleanPreferencesKey("show_next_event")
    val timeProfiles = booleanPreferencesKey("time_profiles")
    val profileFavorites = stringSetPreferencesKey("profile_favorites")
    val searchContacts = booleanPreferencesKey("search_contacts")
    val glitchComments = booleanPreferencesKey("glitch_comments")
    val glitchMischief = booleanPreferencesKey("glitch_mischief")
    val birthday = stringPreferencesKey("birthday")
    val weatherCity = stringPreferencesKey("weather_city")
    val wallpaperFolder = stringPreferencesKey("wallpaper_folder")
    val wallpaperInterval = stringPreferencesKey("wallpaper_interval")
    val wallpaperLastChange = longPreferencesKey("wallpaper_last_change")
    val wallpaperLastImage = stringPreferencesKey("wallpaper_last_image")
    val glitchBuddy = stringPreferencesKey("glitch_buddy")
    val clockStyle = stringPreferencesKey("clock_style")
    val panelSide = stringPreferencesKey("panel_side")
    val panelOpacity = floatPreferencesKey("panel_opacity")
    val focusMinutes = intPreferencesKey("focus_minutes")
    val focusAllowed = stringSetPreferencesKey("focus_allowed")
    val iconStyle = stringPreferencesKey("icon_style")
    val clockFont = stringPreferencesKey("clock_font")
    val appFont = stringPreferencesKey("app_font")
    val clockAlignH = stringPreferencesKey("clock_align_h")
    val clockAlignV = stringPreferencesKey("clock_align_v")
    val alphabetAutoHide = booleanPreferencesKey("alphabet_auto_hide")
    val quickActions = stringPreferencesKey("quick_actions")
    val glitchName = stringPreferencesKey("glitch_name")
    val glitchLook = stringPreferencesKey("glitch_look")
    val glitchTraits = stringPreferencesKey("glitch_traits")
}


/** Grava todos os ajustes (o mesmo formato que [toSettings] lê). */
internal fun MutablePreferences.writeSettings(next: LauncherSettings) {
    this[K.mode] = next.mode.name
    this[K.favorites] = next.favorites.joinToString("\n") { it.encode() }
    this[K.strokeColor] = next.strokeColor
    this[K.strokeAuto] = next.strokeAuto.name
    this[K.strokeDay] = next.strokeDay
    this[K.strokeNight] = next.strokeNight
    this[K.overrides] = next.iconOverrides.map { (k, v) -> "${k.encode()}$SEP$v" }.toSet()
    this[K.showMusic] = next.showMusic
    this[K.firstRunDone] = next.firstRunDone
    if (next.aiPackage != null && next.aiActivity != null) {
        this[K.aiPackage] = next.aiPackage
        this[K.aiActivity] = next.aiActivity
    } else {
        remove(K.aiPackage)
        remove(K.aiActivity)
    }
    this[K.aiX] = next.aiX
    this[K.aiY] = next.aiY
    this[K.showPet] = next.showPet
    this[K.glitchAccessory] = next.glitchAccessory
    this[K.labels] = next.customLabels.map { (k, v) -> "${k.encode()}$SEP$v" }.toSet()
    this[K.hidden] = next.hiddenApps.map { it.encode() }.toSet()
    this[K.folders] = next.folders.map { (name, keys) -> name + SEP + keys.joinToString("\n") { it.encode() } }.toSet()
    this[K.gestureDown] = next.gestureDown.encode()
    this[K.gestureUp] = next.gestureUp.encode()
    if (next.gestureDoubleTap != null) this[K.gestureDoubleTap] = next.gestureDoubleTap.encode() else remove(K.gestureDoubleTap)
    this[K.usage] = next.usage.map { (k, v) -> "${k.encode()}$SEP$v" }.toSet()
    this[K.showMostUsed] = next.showMostUsed
    this[K.swipeAppActions] = next.swipeAppActions
    this[K.showQuickActions] = next.showQuickActions
    this[K.showNote] = next.showNote
    this[K.noteText] = next.noteText
    this[K.showScreenTime] = next.showScreenTime
    this[K.showContacts] = next.showContacts
    this[K.contactShortcuts] = ContactOps.encode(next.contactShortcuts)
    this[K.showNextEvent] = next.showNextEvent
    this[K.timeProfiles] = next.timeProfiles
    this[K.profileFavorites] = next.profileFavorites.map { (name, keys) -> name + SEP + keys.joinToString("\n") { it.encode() } }.toSet()
    this[K.searchContacts] = next.searchContacts
    this[K.glitchComments] = next.glitchComments
    this[K.glitchMischief] = next.glitchMischief
    this[K.birthday] = next.birthday
    this[K.weatherCity] = next.weatherCity
    this[K.wallpaperFolder] = next.wallpaperFolder
    this[K.wallpaperInterval] = next.wallpaperInterval.name
    this[K.wallpaperLastChange] = next.wallpaperLastChange
    this[K.wallpaperLastImage] = next.wallpaperLastImage
    this[K.glitchBuddy] = next.glitchBuddy
    if (next.clockStyle != null) this[K.clockStyle] = next.clockStyle.name else remove(K.clockStyle)
    this[K.panelSide] = next.panelSide.name
    this[K.panelOpacity] = next.panelOpacity
    this[K.focusMinutes] = next.focusMinutes
    this[K.focusAllowed] = next.focusAllowed.map { it.encode() }.toSet()
    this[K.iconStyle] = next.iconStyle.name
    if (next.clockFont != null) this[K.clockFont] = next.clockFont.name else remove(K.clockFont)
    if (next.appFont != null) this[K.appFont] = next.appFont.name else remove(K.appFont)
    if (next.clockAlignH != null) this[K.clockAlignH] = next.clockAlignH.name else remove(K.clockAlignH)
    if (next.clockAlignV != null) this[K.clockAlignV] = next.clockAlignV.name else remove(K.clockAlignV)
    this[K.alphabetAutoHide] = next.alphabetAutoHide
    this[K.quickActions] = QuickActionsOps.encode(next.quickActions)
    this[K.glitchName] = next.glitchName
    this[K.glitchLook] = GlitchLookCodec.encode(next.glitchLook)
    this[K.glitchTraits] = GlitchTraitsCodec.encode(next.glitchTraits)
}

/** Lê os ajustes gravados; chave que não existe vale o padrão. */
internal fun Preferences.toSettings(): LauncherSettings {
    val d = LauncherSettings()
    return LauncherSettings(
        mode = this[K.mode]?.let { runCatching { HomeMode.valueOf(it) }.getOrNull() } ?: d.mode,
        favorites = this[K.favorites]?.split("\n")?.mapNotNull { AppKey.decode(it) } ?: d.favorites,
        strokeColor = this[K.strokeColor] ?: d.strokeColor,
        strokeAuto = this[K.strokeAuto]?.let { runCatching { StrokeAuto.valueOf(it) }.getOrNull() } ?: d.strokeAuto,
        strokeDay = this[K.strokeDay] ?: d.strokeDay,
        strokeNight = this[K.strokeNight] ?: d.strokeNight,
        iconOverrides = this[K.overrides]?.mapNotNull { entry ->
            val i = entry.indexOf(SEP)
            if (i < 0) null else AppKey.decode(entry.substring(0, i))?.let { it to entry.substring(i + 1) }
        }?.toMap() ?: d.iconOverrides,
        showMusic = this[K.showMusic] ?: d.showMusic,
        firstRunDone = this[K.firstRunDone] ?: d.firstRunDone,
        aiPackage = this[K.aiPackage],
        aiActivity = this[K.aiActivity],
        aiX = this[K.aiX] ?: d.aiX,
        aiY = this[K.aiY] ?: d.aiY,
        showPet = this[K.showPet] ?: d.showPet,
        glitchAccessory = this[K.glitchAccessory] ?: d.glitchAccessory,
        customLabels = this[K.labels]?.mapNotNull { entry ->
            val i = entry.indexOf(SEP)
            if (i < 0) null else AppKey.decode(entry.substring(0, i))?.let { it to entry.substring(i + 1) }
        }?.toMap() ?: d.customLabels,
        hiddenApps = this[K.hidden]?.mapNotNull { AppKey.decode(it) }?.toSet() ?: d.hiddenApps,
        folders = this[K.folders]?.mapNotNull { entry ->
            val i = entry.indexOf(SEP)
            if (i <= 0) null else entry.substring(0, i) to entry.substring(i + 1).split("\n").mapNotNull { AppKey.decode(it) }
        }?.toMap()?.toSortedMap() ?: d.folders,
        gestureDown = GestureChoice.decode(this[K.gestureDown]) ?: d.gestureDown,
        gestureUp = GestureChoice.decode(this[K.gestureUp]) ?: d.gestureUp,
        gestureDoubleTap = GestureChoice.decode(this[K.gestureDoubleTap]),
        usage = this[K.usage]?.mapNotNull { entry ->
            val i = entry.indexOf(SEP)
            if (i < 0) null else AppKey.decode(entry.substring(0, i))?.let { k -> entry.substring(i + 1).toFloatOrNull()?.let { k to it } }
        }?.toMap() ?: d.usage,
        showMostUsed = this[K.showMostUsed] ?: d.showMostUsed,
        swipeAppActions = this[K.swipeAppActions] ?: d.swipeAppActions,
        showQuickActions = this[K.showQuickActions] ?: d.showQuickActions,
        showNote = this[K.showNote] ?: d.showNote,
        noteText = this[K.noteText] ?: d.noteText,
        showScreenTime = this[K.showScreenTime] ?: d.showScreenTime,
        showContacts = this[K.showContacts] ?: d.showContacts,
        contactShortcuts = ContactOps.decode(this[K.contactShortcuts]),
        showNextEvent = this[K.showNextEvent] ?: d.showNextEvent,
        timeProfiles = this[K.timeProfiles] ?: d.timeProfiles,
        profileFavorites = this[K.profileFavorites]?.mapNotNull { entry ->
            val i = entry.indexOf(SEP)
            if (i <= 0) null else entry.substring(0, i) to entry.substring(i + 1).split("\n").mapNotNull { AppKey.decode(it) }
        }?.toMap() ?: d.profileFavorites,
        searchContacts = this[K.searchContacts] ?: d.searchContacts,
        glitchComments = this[K.glitchComments] ?: d.glitchComments,
        glitchMischief = this[K.glitchMischief] ?: d.glitchMischief,
        birthday = this[K.birthday] ?: d.birthday,
        weatherCity = this[K.weatherCity] ?: d.weatherCity,
        wallpaperFolder = this[K.wallpaperFolder] ?: d.wallpaperFolder,
        wallpaperInterval = this[K.wallpaperInterval]?.let { runCatching { WallpaperInterval.valueOf(it) }.getOrNull() } ?: d.wallpaperInterval,
        wallpaperLastChange = this[K.wallpaperLastChange] ?: d.wallpaperLastChange,
        wallpaperLastImage = this[K.wallpaperLastImage] ?: d.wallpaperLastImage,
        glitchBuddy = this[K.glitchBuddy] ?: d.glitchBuddy,
        clockStyle = this[K.clockStyle]?.let { runCatching { ClockStyle.valueOf(it) }.getOrNull() },
        panelSide = this[K.panelSide]?.let { runCatching { PanelSide.valueOf(it) }.getOrNull() } ?: d.panelSide,
        panelOpacity = this[K.panelOpacity]?.let { clampPanelOpacity(it) } ?: d.panelOpacity,
        focusMinutes = this[K.focusMinutes]?.let { focusMinutesOrDefault(it) } ?: d.focusMinutes,
        focusAllowed = this[K.focusAllowed]?.mapNotNull { AppKey.decode(it) }?.toSet() ?: d.focusAllowed,
        iconStyle = this[K.iconStyle]?.let { runCatching { IconStyle.valueOf(it) }.getOrNull() } ?: d.iconStyle,
        clockFont = this[K.clockFont]?.let { runCatching { LauncherFont.valueOf(it) }.getOrNull() },
        appFont = this[K.appFont]?.let { runCatching { LauncherFont.valueOf(it) }.getOrNull() },
        clockAlignH = this[K.clockAlignH]?.let { runCatching { ClockAlignH.valueOf(it) }.getOrNull() },
        clockAlignV = this[K.clockAlignV]?.let { runCatching { ClockAlignV.valueOf(it) }.getOrNull() },
        alphabetAutoHide = this[K.alphabetAutoHide] ?: d.alphabetAutoHide,
        quickActions = QuickActionsOps.decode(this[K.quickActions]),
        glitchName = this[K.glitchName]?.let { glitchName(it) } ?: d.glitchName,
        glitchLook = GlitchLookCodec.decode(this[K.glitchLook]),
        glitchTraits = GlitchTraitsCodec.decode(this[K.glitchTraits]),
    )
}
