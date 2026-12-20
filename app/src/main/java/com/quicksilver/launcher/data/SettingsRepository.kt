package com.quicksilver.launcher.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.quicksilver.launcher.model.BackdropMode
import com.quicksilver.launcher.model.FramePreset
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.model.LauncherSettings
import com.quicksilver.launcher.model.SavedCustomColor
import com.quicksilver.launcher.model.ThemePreset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.quicksilverDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "quicksilver_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val BACKDROP_MODE = stringPreferencesKey("backdrop_mode")
        val THEME_PRESET = stringPreferencesKey("theme_preset")
        val CUSTOM_COLOR_HUE = floatPreferencesKey("custom_color_hue")
        val CUSTOM_COLOR_SATURATION = floatPreferencesKey("custom_color_saturation")
        val CUSTOM_COLOR_VALUE = floatPreferencesKey("custom_color_value")
        val SAVED_CUSTOM_COLORS = stringPreferencesKey("saved_custom_colors")
        val FRAME_PRESET = stringPreferencesKey("frame_preset")
        val CUSTOM_FRAME_HUE = floatPreferencesKey("custom_frame_hue")
        val CUSTOM_FRAME_SATURATION = floatPreferencesKey("custom_frame_saturation")
        val CUSTOM_FRAME_VALUE = floatPreferencesKey("custom_frame_value")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")
        val AUTO_DARK_MODE_SCHEDULE = booleanPreferencesKey("auto_dark_mode_schedule")
        val CUSTOM_STATUS_BAR = booleanPreferencesKey("custom_status_bar_enabled")
        val CUSTOM_QUICK_ACCESS = booleanPreferencesKey("custom_quick_access_enabled")
        val CUSTOM_NOTIFICATIONS = booleanPreferencesKey("custom_notifications_enabled")
        val ICON_COLOR_MODE = stringPreferencesKey("icon_color_mode")
        val MONOCHROME_ICONS = booleanPreferencesKey("monochrome_icons")
        val SHOW_DRAWER_ICONS = booleanPreferencesKey("show_drawer_icons")
        val FUZZY_SEARCH_ENABLED = booleanPreferencesKey("fuzzy_search_enabled")
        val OPEN_SEARCH_ON_DRAWER = booleanPreferencesKey("open_search_on_drawer")
        val AUTO_LAUNCH_SINGLE = booleanPreferencesKey("auto_launch_single_match")
        val RADIAL_SLOT_COUNT = intPreferencesKey("radial_slot_count")
        val WHEEL_SMEAR_ENABLED = booleanPreferencesKey("wheel_smear_enabled")
        val HIDDEN_APP_KEYS = stringSetPreferencesKey("hidden_app_keys")
        fun radialSlot(index: Int) = stringPreferencesKey("radial_slot_$index")
    }

    val settings: Flow<LauncherSettings> = context.quicksilverDataStore.data.map { prefs ->
        val backdrop = prefs[Keys.BACKDROP_MODE]?.let { name ->
            BackdropMode.entries.firstOrNull { it.name == name }
        } ?: BackdropMode.WALLPAPER_SCRIM

        val themePreset = prefs[Keys.THEME_PRESET]?.let { name ->
            when (name) {
                "ORANGE" -> ThemePreset.LAMBDA
                else -> ThemePreset.entries.firstOrNull { it.name == name }
            }
        } ?: ThemePreset.COBALT

        val customHue = (prefs[Keys.CUSTOM_COLOR_HUE] ?: 228f).coerceIn(0f, 360f)
        val customSat = (prefs[Keys.CUSTOM_COLOR_SATURATION] ?: 0.72f).coerceIn(0f, 1f)
        val customVal = (prefs[Keys.CUSTOM_COLOR_VALUE] ?: 0.86f).coerceIn(0.15f, 1f)
        val savedColors = decodeSavedColors(prefs[Keys.SAVED_CUSTOM_COLORS])
        val framePreset = prefs[Keys.FRAME_PRESET]?.let { name ->
            FramePreset.entries.firstOrNull { it.name == name }
        } ?: FramePreset.SILVER
        val customFrameHue = (prefs[Keys.CUSTOM_FRAME_HUE] ?: 220f).coerceIn(0f, 360f)
        val customFrameSat = (prefs[Keys.CUSTOM_FRAME_SATURATION] ?: 0.14f).coerceIn(0f, 1f)
        val customFrameVal = (prefs[Keys.CUSTOM_FRAME_VALUE] ?: 0.92f).coerceIn(0.15f, 1f)

        val iconMode = prefs[Keys.ICON_COLOR_MODE]?.let { name ->
            IconColorMode.entries.firstOrNull { it.name == name }
        } ?: if (prefs[Keys.MONOCHROME_ICONS] == false) {
            IconColorMode.ORIGINAL
        } else {
            IconColorMode.SILVER
        }

        val slots = (0 until 8).map { i ->
            prefs[Keys.radialSlot(i)]?.takeIf { it.isNotBlank() }
        }

        LauncherSettings(
            backdropMode = backdrop,
            themePreset = themePreset,
            customColorHue = customHue,
            customColorSaturation = customSat,
            customColorValue = customVal,
            savedCustomColors = savedColors,
            framePreset = framePreset,
            customFrameHue = customFrameHue,
            customFrameSaturation = customFrameSat,
            customFrameValue = customFrameVal,
            darkModeEnabled = prefs[Keys.DARK_MODE_ENABLED] ?: false,
            autoDarkModeSchedule = prefs[Keys.AUTO_DARK_MODE_SCHEDULE] ?: false,
            customStatusBarEnabled = prefs[Keys.CUSTOM_STATUS_BAR] ?: true,
            customQuickAccessEnabled = prefs[Keys.CUSTOM_QUICK_ACCESS] ?: true,
            customNotificationsEnabled = prefs[Keys.CUSTOM_NOTIFICATIONS] ?: true,
            iconColorMode = iconMode,
            showDrawerIcons = prefs[Keys.SHOW_DRAWER_ICONS] ?: false,
            fuzzySearchEnabled = prefs[Keys.FUZZY_SEARCH_ENABLED] ?: true,
            openSearchOnDrawer = prefs[Keys.OPEN_SEARCH_ON_DRAWER] ?: false,
            autoLaunchSingleMatch = prefs[Keys.AUTO_LAUNCH_SINGLE] ?: true,
            radialSlotCount = (prefs[Keys.RADIAL_SLOT_COUNT] ?: 6).coerceIn(6, 8),
            wheelSmearEnabled = prefs[Keys.WHEEL_SMEAR_ENABLED] ?: false,
            hiddenAppKeys = prefs[Keys.HIDDEN_APP_KEYS] ?: emptySet(),
            radialSlots = slots
        )
    }

    suspend fun setBackdropMode(mode: BackdropMode) {
        context.quicksilverDataStore.edit { it[Keys.BACKDROP_MODE] = mode.name }
    }

    suspend fun setThemePreset(preset: ThemePreset) {
        context.quicksilverDataStore.edit { it[Keys.THEME_PRESET] = preset.name }
    }

    suspend fun setCustomColor(hue: Float, saturation: Float, value: Float) {
        context.quicksilverDataStore.edit {
            it[Keys.CUSTOM_COLOR_HUE] = hue.coerceIn(0f, 360f)
            it[Keys.CUSTOM_COLOR_SATURATION] = saturation.coerceIn(0f, 1f)
            it[Keys.CUSTOM_COLOR_VALUE] = value.coerceIn(0.15f, 1f)
        }
    }

    suspend fun setFramePreset(preset: FramePreset) {
        context.quicksilverDataStore.edit { it[Keys.FRAME_PRESET] = preset.name }
    }

    suspend fun setCustomFrameColor(hue: Float, saturation: Float, value: Float) {
        context.quicksilverDataStore.edit {
            it[Keys.CUSTOM_FRAME_HUE] = hue.coerceIn(0f, 360f)
            it[Keys.CUSTOM_FRAME_SATURATION] = saturation.coerceIn(0f, 1f)
            it[Keys.CUSTOM_FRAME_VALUE] = value.coerceIn(0.15f, 1f)
        }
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

    suspend fun setIconColorMode(mode: IconColorMode) {
        context.quicksilverDataStore.edit { it[Keys.ICON_COLOR_MODE] = mode.name }
    }

    suspend fun setShowDrawerIcons(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.SHOW_DRAWER_ICONS] = enabled }
    }

    suspend fun setFuzzySearchEnabled(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.FUZZY_SEARCH_ENABLED] = enabled }
    }

    suspend fun setOpenSearchOnDrawer(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.OPEN_SEARCH_ON_DRAWER] = enabled }
    }

    suspend fun setAutoLaunchSingleMatch(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.AUTO_LAUNCH_SINGLE] = enabled }
    }

    suspend fun setRadialSlotCount(count: Int) {
        val normalized = if (count >= 8) 8 else 6
        context.quicksilverDataStore.edit { it[Keys.RADIAL_SLOT_COUNT] = normalized }
    }

    suspend fun setWheelSmearEnabled(enabled: Boolean) {
        context.quicksilverDataStore.edit { it[Keys.WHEEL_SMEAR_ENABLED] = enabled }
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

    suspend fun hideApp(componentKey: String) {
        context.quicksilverDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_APP_KEYS] ?: emptySet()
            prefs[Keys.HIDDEN_APP_KEYS] = current + componentKey
        }
    }

    suspend fun restoreApp(componentKey: String) {
        context.quicksilverDataStore.edit { prefs ->
            val current = prefs[Keys.HIDDEN_APP_KEYS] ?: emptySet()
            prefs[Keys.HIDDEN_APP_KEYS] = current - componentKey
        }
    }

    suspend fun restoreAllApps() {
        context.quicksilverDataStore.edit { prefs ->
            prefs.remove(Keys.HIDDEN_APP_KEYS)
        }
    }

    suspend fun saveCustomColor(name: String, hue: Float, saturation: Float, value: Float) {
        context.quicksilverDataStore.edit { prefs ->
            val current = decodeSavedColors(prefs[Keys.SAVED_CUSTOM_COLORS])
            val cleanName = name.trim().ifEmpty { "CUSTOM ${current.size + 1}" }
            val entry = SavedCustomColor(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                hue = hue.coerceIn(0f, 360f),
                saturation = saturation.coerceIn(0f, 1f),
                value = value.coerceIn(0.15f, 1f)
            )
            prefs[Keys.SAVED_CUSTOM_COLORS] = encodeSavedColors(current + entry)
        }
    }

    suspend fun deleteSavedCustomColor(id: String) {
        context.quicksilverDataStore.edit { prefs ->
            val current = decodeSavedColors(prefs[Keys.SAVED_CUSTOM_COLORS])
            prefs[Keys.SAVED_CUSTOM_COLORS] = encodeSavedColors(current.filterNot { it.id == id })
        }
    }

    private fun decodeSavedColors(raw: String?): List<SavedCustomColor> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                SavedCustomColor(
                    id = id,
                    name = name,
                    hue = obj.optDouble("h", 228.0).toFloat().coerceIn(0f, 360f),
                    saturation = obj.optDouble("s", 0.72).toFloat().coerceIn(0f, 1f),
                    value = obj.optDouble("v", 0.86).toFloat().coerceIn(0.15f, 1f)
                )
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun encodeSavedColors(items: List<SavedCustomColor>): String {
        val arr = JSONArray()
        for (item in items) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("h", item.hue.toDouble())
                    put("s", item.saturation.toDouble())
                    put("v", item.value.toDouble())
                }
            )
        }
        return arr.toString()
    }
}
