package com.quicksilver.launcher.model

import androidx.compose.runtime.Immutable

enum class BackdropMode(val displayName: String) {
    WALLPAPER_SCRIM("System Wallpaper"),
    STEEL_Y2K("Steel Y2K"),
    OLED_DARK("OLED Dark")
}

enum class ThemePreset(val displayName: String) {
    COBALT("COBALT"),
    ORANGE("ORANGE"),
    CUSTOM("CUSTOM")
}

@Immutable
data class LauncherSettings(
    val backdropMode: BackdropMode = BackdropMode.WALLPAPER_SCRIM,
    val themePreset: ThemePreset = ThemePreset.COBALT,
    val customColorHue: Float = 228f,
    val darkModeEnabled: Boolean = false,
    val autoDarkModeSchedule: Boolean = false,
    val customStatusBarEnabled: Boolean = true,
    val customQuickAccessEnabled: Boolean = true,
    val customNotificationsEnabled: Boolean = true,
    val monochromeIcons: Boolean = true,
    val showDrawerIcons: Boolean = false,
    val autoLaunchSingleMatch: Boolean = true,
    val radialSlotCount: Int = 6,
    /**
     * Component keys ("package/activity") assigned to each slot around the Radial Chrome Hub.
     * Empty or null entries represent unassigned slots.
     */
    val radialSlots: List<String?> = List(8) { null }
)
