package com.quicksilver.launcher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.quicksilver.launcher.model.FramePreset
import com.quicksilver.launcher.model.ThemePreset

@Composable
fun QuicksilverTheme(
    themePreset: ThemePreset = ThemePreset.COBALT,
    customColorHue: Float = 228f,
    customColorSaturation: Float = 0.72f,
    customColorValue: Float = 0.86f,
    framePreset: FramePreset = FramePreset.SILVER,
    customFrameHue: Float = 220f,
    customFrameSaturation: Float = 0.14f,
    customFrameValue: Float = 0.92f,
    darkMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = remember(
        themePreset,
        customColorHue,
        customColorSaturation,
        customColorValue,
        framePreset,
        customFrameHue,
        customFrameSaturation,
        customFrameValue,
        darkMode
    ) {
        QuicksilverColors.applyTheme(
            preset = themePreset,
            customHue = customColorHue,
            customSaturation = customColorSaturation,
            customValue = customColorValue,
            framePreset = framePreset,
            customFrameHue = customFrameHue,
            customFrameSaturation = customFrameSaturation,
            customFrameValue = customFrameValue,
            darkMode = darkMode
        )

        darkColorScheme(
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
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuicksilverTypography,
        content = content
    )
}
