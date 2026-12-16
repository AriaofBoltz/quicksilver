package com.quicksilver.launcher.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.quicksilver.launcher.model.ThemePreset

/**
 * Reactive Neo-Y2K Minimal palette supporting Cobalt (Kaolla2 default),
 * Orange (Amber/Tangerine Chrome), Custom Hue themes, and Dark Mode.
 */
object QuicksilverColors {
    // Metallic Chrome / Gunmetal Bezel ramp (adapts for Dark Mode)
    var ChromeHighlight by mutableStateOf(Color(0xFFF7FAFF))
        private set
    var ChromeBright by mutableStateOf(Color(0xFFDDE5F4))
        private set
    var ChromeMid by mutableStateOf(Color(0xFFA6B4CD))
        private set
    var ChromeShadow by mutableStateOf(Color(0xFF5D6A87))
        private set
    val ChromeDarkEdge = Color(0xFF232C45)

    // Canvas backgrounds
    var SteelCanvasTop by mutableStateOf(Color(0xFF474E5E))
        private set
    var SteelCanvasBottom by mutableStateOf(Color(0xFF2A2F3B))
        private set
    val OledCanvas = Color(0xFF05070E)

    // Invariant Typography & Focus
    val TextPrimary = Color(0xFFF2F6FF)
    var TextOnChrome by mutableStateOf(Color(0xFF1B2447))
        private set
    val AccentFocus = Color(0xFFE7F274)

    // Dynamic Theme Ramp (Compose Snapshot-backed for automatic recomposition)
    var CobaltDeep by mutableStateOf(Color(0xFF131B4D))
        private set
    var CobaltPanel by mutableStateOf(Color(0xFF24348A))
        private set
    var CobaltMid by mutableStateOf(Color(0xFF3347AE))
        private set
    var CobaltGlow by mutableStateOf(Color(0xFF4B64DE))
        private set
    var CobaltSpecular by mutableStateOf(Color(0xFF8AA8FF))
        private set
    var CobaltIce by mutableStateOf(Color(0xFFCDE0FF))
        private set
    var WallpaperScrim by mutableStateOf(Color(0x550A1026))
        private set
    var TextSecondary by mutableStateOf(Color(0xFFB4C5EE))
        private set
    var TextMuted by mutableStateOf(Color(0xFF7B90C4))
        private set
    var ActiveRowHighlight by mutableStateOf(Color(0xFF3A52C8))
        private set
    var DividerCobalt by mutableStateOf(Color(0x448AA8FF))
        private set

    fun applyTheme(preset: ThemePreset, customHue: Float, darkMode: Boolean = false) {
        if (darkMode) {
            ChromeHighlight = Color(0xFFC7D2E8)
            ChromeBright = Color(0xFF94A1BD)
            ChromeMid = Color(0xFF606D8A)
            ChromeShadow = Color(0xFF343E57)
            SteelCanvasTop = Color(0xFF1A1E29)
            SteelCanvasBottom = Color(0xFF0C0F17)
            TextOnChrome = Color(0xFF0B1024)
        } else {
            ChromeHighlight = Color(0xFFF7FAFF)
            ChromeBright = Color(0xFFDDE5F4)
            ChromeMid = Color(0xFFA6B4CD)
            ChromeShadow = Color(0xFF5D6A87)
            SteelCanvasTop = Color(0xFF474E5E)
            SteelCanvasBottom = Color(0xFF2A2F3B)
            TextOnChrome = Color(0xFF1B2447)
        }

        when (preset) {
            ThemePreset.COBALT -> {
                if (darkMode) {
                    CobaltDeep = Color(0xFF070A18)
                    CobaltPanel = Color(0xFF11183D)
                    CobaltMid = Color(0xFF1C2863)
                    CobaltGlow = Color(0xFF2E43A6)
                    CobaltSpecular = Color(0xFF6B89E8)
                    CobaltIce = Color(0xFFAEC4FA)
                    WallpaperScrim = Color(0xB8040612)
                    TextSecondary = Color(0xFF9AB0E6)
                    TextMuted = Color(0xFF6175A8)
                    ActiveRowHighlight = Color(0xFF23358A)
                    DividerCobalt = Color(0x446B89E8)
                } else {
                    CobaltDeep = Color(0xFF131B4D)
                    CobaltPanel = Color(0xFF24348A)
                    CobaltMid = Color(0xFF3347AE)
                    CobaltGlow = Color(0xFF4B64DE)
                    CobaltSpecular = Color(0xFF8AA8FF)
                    CobaltIce = Color(0xFFCDE0FF)
                    WallpaperScrim = Color(0x550A1026)
                    TextSecondary = Color(0xFFB4C5EE)
                    TextMuted = Color(0xFF7B90C4)
                    ActiveRowHighlight = Color(0xFF3A52C8)
                    DividerCobalt = Color(0x448AA8FF)
                }
            }
            ThemePreset.ORANGE -> {
                if (darkMode) {
                    CobaltDeep = Color(0xFF140702)
                    CobaltPanel = Color(0xFF361504)
                    CobaltMid = Color(0xFF5C2408)
                    CobaltGlow = Color(0xFFA84712)
                    CobaltSpecular = Color(0xFFE07D38)
                    CobaltIce = Color(0xFFF5C39B)
                    WallpaperScrim = Color(0xB8120602)
                    TextSecondary = Color(0xFFE0B18B)
                    TextMuted = Color(0xFFA16F4B)
                    ActiveRowHighlight = Color(0xFF7D330C)
                    DividerCobalt = Color(0x44E07D38)
                } else {
                    CobaltDeep = Color(0xFF471A05)
                    CobaltPanel = Color(0xFF8F3609)
                    CobaltMid = Color(0xFFB8490E)
                    CobaltGlow = Color(0xFFE86A1E)
                    CobaltSpecular = Color(0xFFFFA55C)
                    CobaltIce = Color(0xFFFFDEC2)
                    WallpaperScrim = Color(0x55240D03)
                    TextSecondary = Color(0xFFF2C8A4)
                    TextMuted = Color(0xFFC48B62)
                    ActiveRowHighlight = Color(0xFFD45B17)
                    DividerCobalt = Color(0x44FFA55C)
                }
            }
            ThemePreset.CUSTOM -> {
                val h = customHue.coerceIn(0f, 360f)
                if (darkMode) {
                    val spec = Color.hsv(h, 0.52f, 0.88f)
                    CobaltDeep = Color.hsv(h, 0.82f, 0.10f)
                    CobaltPanel = Color.hsv(h, 0.78f, 0.24f)
                    CobaltMid = Color.hsv(h, 0.74f, 0.38f)
                    CobaltGlow = Color.hsv(h, 0.70f, 0.62f)
                    CobaltSpecular = spec
                    CobaltIce = Color.hsv(h, 0.28f, 0.94f)
                    WallpaperScrim = Color.hsv(h, 0.78f, 0.06f).copy(alpha = 0.72f)
                    TextSecondary = Color.hsv(h, 0.30f, 0.86f)
                    TextMuted = Color.hsv(h, 0.38f, 0.62f)
                    ActiveRowHighlight = Color.hsv(h, 0.74f, 0.50f)
                    DividerCobalt = spec.copy(alpha = 0.27f)
                } else {
                    val spec = Color.hsv(h, 0.46f, 1.0f)
                    CobaltDeep = Color.hsv(h, 0.80f, 0.28f)
                    CobaltPanel = Color.hsv(h, 0.76f, 0.52f)
                    CobaltMid = Color.hsv(h, 0.72f, 0.66f)
                    CobaltGlow = Color.hsv(h, 0.68f, 0.86f)
                    CobaltSpecular = spec
                    CobaltIce = Color.hsv(h, 0.22f, 1.0f)
                    WallpaperScrim = Color.hsv(h, 0.75f, 0.14f).copy(alpha = 0.34f)
                    TextSecondary = Color.hsv(h, 0.26f, 0.94f)
                    TextMuted = Color.hsv(h, 0.34f, 0.76f)
                    ActiveRowHighlight = Color.hsv(h, 0.72f, 0.78f)
                    DividerCobalt = spec.copy(alpha = 0.27f)
                }
            }
        }
    }
}
