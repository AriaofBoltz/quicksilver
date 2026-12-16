package com.quicksilver.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quicksilver.launcher.model.BackdropMode
import com.quicksilver.launcher.model.LauncherSettings
import com.quicksilver.launcher.model.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.quicksilverDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "quicksilver_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BACKDROP_MODE = stringPreferencesKey("backdrop_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_COLOR_HUE = floatPreferencesKey("custom_color_hue")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
        val AUTO_DARK_MODE_SCHEDULE = booleanPreferencesKey("auto_dark_mode_schedule")
        val CUSTOM_STATUS_BAR = booleanPreferencesKey("custom_status_bar_enabled")
        val CUSTOM_QUICK_ACCESS = booleanPreferencesKey("custom_quick_access_enabled")
        val CUSTOM_NOTIFICATIONS = booleanPreferencesKey("custom_notifications_enabled")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons")
        val SHOW_DRAWER_ICONS = booleanPreferencesKey("show_drawer_icons")
        val AUTO_LAUNCH_SINGLE = booleanPreferencesKey("auto_launch_single_match")
        val RADIAL_SLOT_COUNT = intPreferencesKey("radial_slot_count")
        fun radialSlot(index: Int) = stringPreferencesKey("radial_slot_$index")
    }

    val settings: Flow<LauncherSettings> = context.quicksilverDataStore.data.map { prefs ->
        val backdrop = prefs[Keys.BACKDROP_MODE]?.let { name ->
            BackdropMode.entries.firstOrNull { it.name == name }
        } ?: BackdropMode.WALLPAPER_SCRIM

        val themePreset = prefs[Keys.THEME_PRESET]?.let { name ->
            ThemePreset.entries.firstOrNull { it.name == name }
        } ?: ThemePreset.COBALT

        val customHue = (prefs[Keys.CUSTOM_COLOR_HUE] ?: 228f).coerceIn(0f, 360f)

        val slots = (0 until 8).map { i ->
            prefs[Keys.radialSlot(i)]?.takeIf { it.isNotBlank() }
        }

        LauncherSettings(
            backdropMode = backdrop,
            themePreset = themePreset,
            customColorHue = customHue,
            darkModeEnabled = prefs[Keys.DARK_MODE_ENABLED] ?: false,
            autoDarkModeSchedule = prefs[Keys.AUTO_DARK_MODE_SCHEDULE] ?: false,
            customStatusBarEnabled = prefs[Keys.CUSTOM_STATUS_BAR] ?: true,
            customQuickAccessEnabled = prefs[Keys.CUSTOM_QUICK_ACCESS] ?: true,
            customNotificationsEnabled = prefs[Keys.CUSTOM_NOTIFICATIONS] ?: true,
            monochromeIcons = prefs[Keys.MONOCHROME_ICONS] ?: true,
            showDrawerIcons = prefs[Keys.SHOW_DRAWER_ICONS] ?: false,
            autoLaunchSingleMatch = prefs[Keys.AUTO_LAUNCH_SINGLE] ?: true,
            radialSlotCount = (prefs[Keys.RADIAL_SLOT_COUNT] ?: 6).coerceIn(6, 8),
            radialSlots = slots
        )
    }

    suspend fun setBackdropMode(mode: BackdropMode) {
        context.quicksilverDataStore.edit { it[Keys.BACKDROP_MODE] = mode.name }
    }

    suspend fun setThemePreset(preset: ThemePreset) {
        context.quicksilverDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setCustomColorHue(hue: Float) {
        context.quicksilverDataStore.edit { it[Keys.CUSTOM_COLOR_HUE] = hue.coerceIn(0f, 360f) }
    }

    suspend fun setDarkModeEnabled(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.DARK_MODE_ENABLED] = enabled }
    }

    suspend fun setAutoDarkModeSchedule(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.AUTO_DARK_MODE_SCHEDULE] = enabled }
    }

    suspend fun setCustomStatusBarEnabled(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.CUSTOM_STATUS_BAR] = enabled }
    }

    suspend fun setCustomQuickAccessEnabled(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.CUSTOM_QUICK_ACCESS] = enabled }
    }

    suspend fun setCustomNotificationsEnabled(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.CUSTOM_NOTIFICATIONS] = enabled }
    }

    suspend fun setMonochromeIcons(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.MONOCHROME_ICONS] = enabled }
    }

    suspend fun setShowDrawerIcons(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.SHOW_DRAWER_ICONS] = enabled }
    }

    suspend fun setAutoLaunchSingleMatch(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.AUTO_LAUNCH_SINGLE] = enabled }
    }

    suspend fun setRadialSlotCount(count: Int) {
        val normalized = if (count >= 8) 8 else 6
        context.quicksilverDataStore.edit { it[Keys.RADIAL_SLOT_COUNT] = normalized }
    }

    suspend fun setRadialSlot(index: Int, componentKey: String?) {
        if (index !in 0..7) return
        context.quicksilverDataStore.edit { prefs ->
            if (componentKey.isNullOrBlank()) {
                prefs.remove(Keys.radialSlot(index))
            } else {
                prefs[Keys.radialSlot(index)] = componentKey
            }
        }
    }
}
