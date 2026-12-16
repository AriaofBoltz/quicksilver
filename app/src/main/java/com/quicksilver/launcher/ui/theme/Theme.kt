package com.quicksilver.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.quicksilver.launcher.model.ThemePreset

@Composable
fun QuicksilverTheme(
    themePreset: ThemePreset = ThemePreset.COBALT,
    customColorHue: Float = 228f,
    darkMode: Boolean = false,
    content: @Composable () -> Unit
) {
    QuicksilverColors.applyTheme(themePreset, customColorHue, darkMode)

    val colorScheme = darkColorScheme(
        primary = QuicksilverColors.CobaltGlow,
        onPrimary = QuicksilverColors.TextPrimary,
        secondary = QuicksilverColors.ChromeBright,
        onSecondary = QuicksilverColors.TextOnChrome,
        background = QuicksilverColors.OledCanvas,
        onBackground = QuicksilverColors.TextPrimary,
        surface = QuicksilverColors.CobaltDeep,
        onSurface = QuicksilverColors.TextPrimary,
        outline = QuicksilverColors.ChromeMid
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuicksilverTypography,
        content = content
    )
}
