package com.quicksilver.launcher.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.quicksilver.launcher.model.FramePreset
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

    fun applyTheme(
        preset: ThemePreset,
        customHue: Float,
        customSaturation: Float = 0.72f,
        customValue: Float = 0.86f,
        framePreset: FramePreset = FramePreset.SILVER,
        customFrameHue: Float = 220f,
        customFrameSaturation: Float = 0.14f,
        customFrameValue: Float = 0.92f,
        darkMode: Boolean = false
    ) {
        if (darkMode) {
            SteelCanvasTop = Color(0xFF1A1E29)
            SteelCanvasBottom = Color(0xFF0C0F17)
        } else {
            SteelCanvasTop = Color(0xFF474E5E)
            SteelCanvasBottom = Color(0xFF2A2F3B)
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
            ThemePreset.LAMBDA -> {
                if (darkMode) {
                    CobaltDeep = Color(0xFF170E00)
                    CobaltPanel = Color(0xFF3D2600)
                    CobaltMid = Color(0xFF694100)
                    CobaltGlow = Color(0xFFBF7800)
                    CobaltSpecular = Color(0xFFFFB838)
                    CobaltIce = Color(0xFFFFE5B8)
                    WallpaperScrim = Color(0xB8140C00)
                    TextSecondary = Color(0xFFF0CB8B)
                    TextMuted = Color(0xFFB38B4D)
                    ActiveRowHighlight = Color(0xFF8F5900)
                    DividerCobalt = Color(0x44FFB838)
                } else {
                    CobaltDeep = Color(0xFF472C00)
                    CobaltPanel = Color(0xFF8C5800)
                    CobaltMid = Color(0xFFC47B00)
                    CobaltGlow = Color(0xFFFFA000)
                    CobaltSpecular = Color(0xFFFFC45C)
                    CobaltIce = Color(0xFFFFECC9)
                    WallpaperScrim = Color(0x55241600)
                    TextSecondary = Color(0xFFFFDDA1)
                    TextMuted = Color(0xFFD4A359)
                    ActiveRowHighlight = Color(0xFFE08D00)
                    DividerCobalt = Color(0x44FFC45C)
                }
            }
            ThemePreset.AMETHYST -> {
                if (darkMode) {
                    CobaltDeep = Color(0xFF0E081F)
                    CobaltPanel = Color(0xFF23154D)
                    CobaltMid = Color(0xFF3C2582)
                    CobaltGlow = Color(0xFF6B42C7)
                    CobaltSpecular = Color(0xFFA782FF)
                    CobaltIce = Color(0xFFE0D1FF)
                    WallpaperScrim = Color(0xB80A0517)
                    TextSecondary = Color(0xFFC7B3F7)
                    TextMuted = Color(0xFF8970C4)
                    ActiveRowHighlight = Color(0xFF52329E)
                    DividerCobalt = Color(0x44A782FF)
                } else {
                    CobaltDeep = Color(0xFF24144D)
                    CobaltPanel = Color(0xFF462791)
                    CobaltMid = Color(0xFF673CC4)
                    CobaltGlow = Color(0xFF8D5AFF)
                    CobaltSpecular = Color(0xFFB796FF)
                    CobaltIce = Color(0xFFE8DBFF)
                    WallpaperScrim = Color(0x55140A2E)
                    TextSecondary = Color(0xFFD6C2FF)
                    TextMuted = Color(0xFF9F84DB)
                    ActiveRowHighlight = Color(0xFF7A4BE8)
                    DividerCobalt = Color(0x44B796FF)
                }
            }
            ThemePreset.CUSTOM -> {
                val h = customHue.coerceIn(0f, 360f)
                val s = customSaturation.coerceIn(0f, 1f)
                val v = customValue.coerceIn(0.22f, 1f)
                if (darkMode) {
                    val spec = Color.hsv(h, (s * 0.72f).coerceIn(0f, 1f), (v * 0.92f).coerceAtLeast(0.42f))
                    CobaltDeep = Color.hsv(h, (s * 1.05f).coerceIn(0f, 1f), (v * 0.14f).coerceIn(0.06f, 0.16f))
                    CobaltPanel = Color.hsv(h, (s * 1.02f).coerceIn(0f, 1f), (v * 0.30f).coerceIn(0.12f, 0.32f))
                    CobaltMid = Color.hsv(h, s, (v * 0.46f).coerceIn(0.20f, 0.48f))
                    CobaltGlow = Color.hsv(h, s, (v * 0.72f).coerceIn(0.30f, 0.74f))
                    CobaltSpecular = spec
                    CobaltIce = Color.hsv(h, (s * 0.36f).coerceIn(0f, 1f), 0.95f)
                    WallpaperScrim = Color.hsv(h, s, 0.06f).copy(alpha = 0.72f)
                    TextSecondary = Color.hsv(h, (s * 0.40f).coerceIn(0f, 1f), 0.88f)
                    TextMuted = Color.hsv(h, (s * 0.50f).coerceIn(0f, 1f), 0.64f)
                    ActiveRowHighlight = Color.hsv(h, s, (v * 0.58f).coerceIn(0.25f, 0.60f))
                    DividerCobalt = spec.copy(alpha = 0.27f)
                } else {
                    val spec = Color.hsv(h, (s * 0.64f).coerceIn(0f, 1f), 1.0f)
                    CobaltDeep = Color.hsv(h, (s * 1.08f).coerceIn(0f, 1f), (v * 0.34f).coerceIn(0.14f, 0.36f))
                    CobaltPanel = Color.hsv(h, (s * 1.02f).coerceIn(0f, 1f), (v * 0.62f).coerceIn(0.26f, 0.64f))
                    CobaltMid = Color.hsv(h, s, (v * 0.78f).coerceIn(0.34f, 0.80f))
                    CobaltGlow = Color.hsv(h, s, v)
                    CobaltSpecular = spec
                    CobaltIce = Color.hsv(h, (s * 0.30f).coerceIn(0f, 1f), 1.0f)
                    WallpaperScrim = Color.hsv(h, s, 0.14f).copy(alpha = 0.34f)
                    TextSecondary = Color.hsv(h, (s * 0.36f).coerceIn(0f, 1f), 0.94f)
                    TextMuted = Color.hsv(h, (s * 0.46f).coerceIn(0f, 1f), 0.76f)
                    ActiveRowHighlight = Color.hsv(h, s, (v * 0.90f).coerceIn(0.36f, 0.92f))
                    DividerCobalt = spec.copy(alpha = 0.27f)
                }
            }
        }

        applyFrameColor(
            framePreset = framePreset,
            customHue = customFrameHue,
            customSaturation = customFrameSaturation,
            customValue = customFrameValue,
            darkMode = darkMode
        )
    }

    private fun applyFrameColor(
        framePreset: FramePreset,
        customHue: Float,
        customSaturation: Float,
        customValue: Float,
        darkMode: Boolean
    ) {
        when (framePreset) {
            FramePreset.SILVER -> {
                if (darkMode) {
                    ChromeHighlight = Color(0xFFC7D2E8)
                    ChromeBright = Color(0xFF94A1BD)
                    ChromeMid = Color(0xFF606D8A)
                    ChromeShadow = Color(0xFF343E57)
                } else {
                    ChromeHighlight = Color(0xFFF7FAFF)
                    ChromeBright = Color(0xFFDDE5F4)
                    ChromeMid = Color(0xFFA6B4CD)
                    ChromeShadow = Color(0xFF5D6A87)
                }
            }
            FramePreset.OBSIDIAN -> {
                ChromeHighlight = Color(0xFF4A5368)
                ChromeBright = Color(0xFF2E3545)
                ChromeMid = Color(0xFF1C212E)
                ChromeShadow = Color(0xFF0D1017)
            }
            FramePreset.GOLD -> {
                if (darkMode) {
                    ChromeHighlight = Color(0xFFEBD089)
                    ChromeBright = Color(0xFFC49E45)
                    ChromeMid = Color(0xFF8C6B1F)
                    ChromeShadow = Color(0xFF4D3809)
                } else {
                    ChromeHighlight = Color(0xFFFFF4CC)
                    ChromeBright = Color(0xFFF0CB69)
                    ChromeMid = Color(0xFFC2972F)
                    ChromeShadow = Color(0xFF785A12)
                }
            }
            FramePreset.COPPER -> {
                if (darkMode) {
                    ChromeHighlight = Color(0xFFE0A389)
                    ChromeBright = Color(0xFFB56E50)
                    ChromeMid = Color(0xFF7D422A)
                    ChromeShadow = Color(0xFF421F11)
                } else {
                    ChromeHighlight = Color(0xFFFFE5DA)
                    ChromeBright = Color(0xFFE89B7B)
                    ChromeMid = Color(0xFFB86746)
                    ChromeShadow = Color(0xFF6E351F)
                }
            }
            FramePreset.THEME -> {
                ChromeHighlight = CobaltIce
                ChromeBright = CobaltSpecular
                ChromeMid = CobaltMid
                ChromeShadow = CobaltDeep
            }
            FramePreset.CUSTOM -> {
                val h = customHue.coerceIn(0f, 360f)
                val s = customSaturation.coerceIn(0f, 1f)
                val v = customValue.coerceIn(0.15f, 1f)
                ChromeHighlight = Color.hsv(h, (s * 0.45f).coerceIn(0f, 1f), (v * 1.14f).coerceIn(0.22f, 1f))
                ChromeBright = Color.hsv(h, s, v)
                ChromeMid = Color.hsv(h, (s * 1.05f).coerceIn(0f, 1f), (v * 0.72f).coerceIn(0.12f, 0.85f))
                ChromeShadow = Color.hsv(h, (s * 1.10f).coerceIn(0f, 1f), (v * 0.42f).coerceIn(0.06f, 0.60f))
            }
        }

        // Ensure crisp header text contrast on both bright metallic and dark obsidian frames
        TextOnChrome = if (ChromeBright.luminance() < 0.32f) {
            Color(0xFFF2F6FF)
        } else {
            Color(0xFF141B38)
        }
    }
}
