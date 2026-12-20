package com.quicksilver.launcher.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicksilver.launcher.BuildConfig
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.model.BackdropMode
import com.quicksilver.launcher.model.FramePreset
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.model.LauncherSettings
import com.quicksilver.launcher.model.MediaState
import com.quicksilver.launcher.model.SavedCustomColor
import com.quicksilver.launcher.model.ThemePreset
import com.quicksilver.launcher.ui.components.AppGlyph
import com.quicksilver.launcher.ui.components.ChamferedCobaltPanel
import com.quicksilver.launcher.ui.components.CloseGlyphIcon
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import kotlin.math.roundToInt

private enum class ConfigTab(val label: String) {
    APPEARANCE("STYLE"),
    SHELL("SHELL"),
    SYSTEM("SYSTEM")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsOverlay(
    settings: LauncherSettings,
    hiddenApps: List<AppInfo>,
    isDarkModeActive: Boolean,
    mediaState: MediaState,
    onBackdropModeChange: (BackdropMode) -> Unit,
    onThemePresetChange: (ThemePreset) -> Unit,
    onCustomColorChange: (Float, Float, Float) -> Unit,
    onSaveCustomColor: (String, Float, Float, Float) -> Unit,
    onDeleteSavedCustomColor: (String) -> Unit,
    onFramePresetChange: (FramePreset) -> Unit,
    onCustomFrameColorChange: (Float, Float, Float) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onAutoDarkModeScheduleChange: (Boolean) -> Unit,
    onCustomStatusBarChange: (Boolean) -> Unit,
    onCustomQuickAccessChange: (Boolean) -> Unit,
    onCustomNotificationsChange: (Boolean) -> Unit,
    onIconColorModeChange: (IconColorMode) -> Unit,
    onShowDrawerIconsChange: (Boolean) -> Unit,
    onFuzzySearchChange: (Boolean) -> Unit,
    onOpenSearchOnDrawerChange: (Boolean) -> Unit,
    onAutoLaunchChange: (Boolean) -> Unit,
    onRadialSlotCountChange: (Int) -> Unit,
    onWheelSmearChange: (Boolean) -> Unit,
    onRestoreApp: (String) -> Unit,
    onRestoreAllHiddenApps: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(ConfigTab.APPEARANCE) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QuicksilverColors.OledCanvas.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        ChamferedCobaltPanel(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            topStartChamfer = 16.dp,
            topEndChamfer = 16.dp,
            bottomEndChamfer = 16.dp,
            bottomStartChamfer = 16.dp,
            panelAlpha = 0.96f
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Sticky Brushed-Chrome Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    QuicksilverColors.ChromeBright,
                                    QuicksilverColors.ChromeHighlight,
                                    QuicksilverColors.ChromeMid
                                )
                            )
                        )
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "CONFIG // QUICKSILVER",
                        style = MaterialTheme.typography.titleSmall,
                        color = QuicksilverColors.TextOnChrome
                    )
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CloseGlyphIcon(size = 12.dp, tint = QuicksilverColors.TextOnChrome)
                    }
                }

                // Segmented Category Tab Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(QuicksilverColors.CobaltDeep.copy(alpha = 0.75f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ConfigTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val tabShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(tabShape)
                                .background(
                                    if (selected) QuicksilverColors.CobaltGlow.copy(alpha = 0.85f)
                                    else Color.Transparent,
                                    tabShape
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) QuicksilverColors.ChromeHighlight.copy(alpha = 0.85f)
                                    else QuicksilverColors.DividerCobalt.copy(alpha = 0.5f),
                                    shape = tabShape
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeTab = tab
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) QuicksilverColors.ChromeHighlight else QuicksilverColors.TextMuted
                            )
                        }
                    }
                }

                // Tab Content Body
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                    label = "configTabContent"
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (tab) {
                            ConfigTab.APPEARANCE -> {
                                // Theme & Palette Card
                                SettingsSectionCard(title = "THEME & COLOR") {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        ThemePreset.entries.chunked(2).forEach { rowPresets ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowPresets.forEach { preset ->
                                                    val dotColor = when (preset) {
                                                        ThemePreset.COBALT -> Color(0xFF4B64DE)
                                                        ThemePreset.LAMBDA -> Color(0xFFFFA000)
                                                        ThemePreset.AMETHYST -> Color(0xFF8D5AFF)
                                                        ThemePreset.CUSTOM -> Color.hsv(
                                                            settings.customColorHue.coerceIn(0f, 360f),
                                                            settings.customColorSaturation.coerceIn(0f, 1f),
                                                            settings.customColorValue.coerceIn(0.22f, 1f)
                                                        )
                                                    }
                                                    SelectablePillChip(
                                                        text = preset.displayName.lowercase().replaceFirstChar { it.uppercase() },
                                                        selected = settings.themePreset == preset,
                                                        dotColor = dotColor,
                                                        useDotColorAsFill = true,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onThemePresetChange(preset)
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = settings.themePreset == ThemePreset.CUSTOM) {
                                        var saveName by remember { mutableStateOf("") }
                                        Column {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            SquareColorPicker(
                                                hue = settings.customColorHue,
                                                saturation = settings.customColorSaturation,
                                                value = settings.customColorValue,
                                                onColorChange = onCustomColorChange
                                            )

                                            Spacer(modifier = Modifier.height(10.dp))

                                            // Name & Save Custom Color Row
                                            val inputShape = RoundedCornerShape(10.dp)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(inputShape)
                                                        .background(QuicksilverColors.CobaltPanel.copy(alpha = 0.38f), inputShape)
                                                        .border(1.dp, QuicksilverColors.DividerCobalt, inputShape)
                                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                                ) {
                                                    if (saveName.isEmpty()) {
                                                        Text(
                                                            text = "COLOR NAME...",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = QuicksilverColors.TextMuted
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = saveName,
                                                        onValueChange = { saveName = it.take(20) },
                                                        singleLine = true,
                                                        textStyle = MaterialTheme.typography.labelSmall.copy(
                                                            color = QuicksilverColors.TextPrimary
                                                        ),
                                                        cursorBrush = SolidColor(QuicksilverColors.AccentFocus),
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .clip(inputShape)
                                                        .background(QuicksilverColors.CobaltGlow.copy(alpha = 0.72f), inputShape)
                                                        .border(1.dp, QuicksilverColors.ChromeHighlight, inputShape)
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onSaveCustomColor(
                                                                saveName,
                                                                settings.customColorHue,
                                                                settings.customColorSaturation,
                                                                settings.customColorValue
                                                            )
                                                            saveName = ""
                                                        }
                                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                                ) {
                                                    Text(
                                                        text = "SAVE",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = QuicksilverColors.ChromeHighlight
                                                    )
                                                }
                                            }

                                            if (settings.savedCustomColors.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(10.dp))
                                                Text(
                                                    text = "SAVED PALETTES",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = QuicksilverColors.TextMuted,
                                                    modifier = Modifier.padding(bottom = 6.dp)
                                                )
                                                FlowRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    settings.savedCustomColors.forEach { saved ->
                                                        SavedColorChip(
                                                            saved = saved,
                                                            onSelect = {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onCustomColorChange(saved.hue, saved.saturation, saved.value)
                                                            },
                                                            onDelete = {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onDeleteSavedCustomColor(saved.id)
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    CardItemDivider()

                                    SettingSwitchRow(
                                        title = "Dark mode",
                                        subtitle = if (settings.autoDarkModeSchedule) {
                                            if (isDarkModeActive) "Scheduled on (19:00–21:00)"
                                            else "Scheduled off until 19:00"
                                        } else {
                                            "Low-glare obsidian & gunmetal chrome"
                                        },
                                        checked = isDarkModeActive,
                                        onToggle = {
                                            if (settings.autoDarkModeSchedule) {
                                                onAutoDarkModeScheduleChange(false)
                                                onDarkModeChange(!isDarkModeActive)
                                            } else {
                                                onDarkModeChange(!settings.darkModeEnabled)
                                            }
                                        }
                                    )

                                    CardItemDivider()

                                    SettingSwitchRow(
                                        title = "Auto dark (7pm – 9pm)",
                                        subtitle = "Turn on at 19:00 and off at 21:00",
                                        checked = settings.autoDarkModeSchedule,
                                        onToggle = { onAutoDarkModeScheduleChange(!settings.autoDarkModeSchedule) }
                                    )
                                }

                                // Frame / Bezel Color Card
                                SettingsSectionCard(title = "FRAME COLOR") {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FramePreset.entries.chunked(3).forEach { rowFrames ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                rowFrames.forEach { preset ->
                                                    val dotColor = when (preset) {
                                                        FramePreset.SILVER -> Color(0xFFDDE5F4)
                                                        FramePreset.OBSIDIAN -> Color(0xFF2E3545)
                                                        FramePreset.GOLD -> Color(0xFFF0CB69)
                                                        FramePreset.COPPER -> Color(0xFFE89B7B)
                                                        FramePreset.THEME -> QuicksilverColors.CobaltSpecular
                                                        FramePreset.CUSTOM -> Color.hsv(
                                                            settings.customFrameHue.coerceIn(0f, 360f),
                                                            settings.customFrameSaturation.coerceIn(0f, 1f),
                                                            settings.customFrameValue.coerceIn(0.15f, 1f)
                                                        )
                                                    }
                                                    SelectablePillChip(
                                                        text = preset.displayName.lowercase().replaceFirstChar { it.uppercase() },
                                                        selected = settings.framePreset == preset,
                                                        dotColor = dotColor,
                                                        onClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onFramePresetChange(preset)
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = settings.framePreset == FramePreset.CUSTOM) {
                                        Column {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            SquareColorPicker(
                                                hue = settings.customFrameHue,
                                                saturation = settings.customFrameSaturation,
                                                value = settings.customFrameValue,
                                                onColorChange = onCustomFrameColorChange
                                            )
                                        }
                                    }
                                }

                                // Backdrop Card
                                SettingsSectionCard(title = "BACKDROP SURFACE") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BackdropMode.entries.forEach { mode ->
                                            SelectablePillChip(
                                                text = when (mode) {
                                                    BackdropMode.WALLPAPER_SCRIM -> "Wallpaper"
                                                    BackdropMode.STEEL_Y2K -> "Steel Y2K"
                                                },
                                                selected = settings.backdropMode == mode,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onBackdropModeChange(mode)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                // Icons Card
                                SettingsSectionCard(title = "ICONOGRAPHY") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        IconColorMode.entries.forEach { mode ->
                                            val dotColor = when (mode) {
                                                IconColorMode.SILVER -> QuicksilverColors.ChromeHighlight
                                                IconColorMode.THEME -> QuicksilverColors.CobaltSpecular
                                                IconColorMode.ORIGINAL -> null
                                            }
                                            SelectablePillChip(
                                                text = mode.displayName.lowercase().replaceFirstChar { it.uppercase() },
                                                selected = settings.iconColorMode == mode,
                                                dotColor = dotColor,
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onIconColorModeChange(mode)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    CardItemDivider()
                                    SettingSwitchRow(
                                        title = "Playlist drawer icons",
                                        subtitle = "Show compact icons beside app names",
                                        checked = settings.showDrawerIcons,
                                        onToggle = { onShowDrawerIconsChange(!settings.showDrawerIcons) }
                                    )
                                }
                            }

                            ConfigTab.SHELL -> {
                                // Radial Hub & Search Card
                                SettingsSectionCard(title = "RADIAL HUB & SEARCH") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        SelectablePillChip(
                                            text = "6 slots",
                                            selected = settings.radialSlotCount == 6,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRadialSlotCountChange(6)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        SelectablePillChip(
                                            text = "8 slots",
                                            selected = settings.radialSlotCount == 8,
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onRadialSlotCountChange(8)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    CardItemDivider()

                                    SettingSwitchRow(
                                        title = "Wheel smear effect",
                                        subtitle = "Tapered motion trail when flicking around the hub",
                                        checked = settings.wheelSmearEnabled,
                                        onToggle = { onWheelSmearChange(!settings.wheelSmearEnabled) }
                                    )

                                    CardItemDivider()

                                    SettingSwitchRow(
                                        title = "Fuzzy search",
                                        subtitle = "Match acronyms and loose letter sequences",
                                        checked = settings.fuzzySearchEnabled,
                                        onToggle = { onFuzzySearchChange(!settings.fuzzySearchEnabled) }
                                    )

                                    CardItemDivider()

                                    SettingSwitchRow(
                                        title = "Auto-open search",
                                        subtitle = "Focus search bar when opening all apps",
                                        checked = settings.openSearchOnDrawer,
                                        onToggle = { onOpenSearchOnDrawerChange(!settings.openSearchOnDrawer) }
                                    )

                                    CardItemDivider()

                                    SettingSwitchRow(
                                        title = "Instant auto-launch",
                                        subtitle = "Launch when 1 search match remains",
                                        checked = settings.autoLaunchSingleMatch,
                                        onToggle = { onAutoLaunchChange(!settings.autoLaunchSingleMatch) }
                                    )
                                }

                                // Custom System Shell Card
                                SettingsSectionCard(title = "CUSTOM SYSTEM SHELL") {
                                    SettingSwitchRow(
                                        title = "Custom status bar",
                                        subtitle = "Hide Android bar & use Neo-Y2K strip",
                                        checked = settings.customStatusBarEnabled,
                                        onToggle = { onCustomStatusBarChange(!settings.customStatusBarEnabled) }
                                    )
                                    CardItemDivider()
                                    SettingSwitchRow(
                                        title = "Quick access shade",
                                        subtitle = "Caustic sphere toggles & scrubbers",
                                        checked = settings.customQuickAccessEnabled,
                                        onToggle = { onCustomQuickAccessChange(!settings.customQuickAccessEnabled) }
                                    )
                                    CardItemDivider()
                                    SettingSwitchRow(
                                        title = "Notification center",
                                        subtitle = "Swipeable alerts with app icons",
                                        checked = settings.customNotificationsEnabled,
                                        onToggle = { onCustomNotificationsChange(!settings.customNotificationsEnabled) }
                                    )
                                }

                                // Hidden Apps Card
                                SettingsSectionCard(
                                    title = if (hiddenApps.isEmpty()) "HIDDEN APPS" else "HIDDEN APPS (${hiddenApps.size})"
                                ) {
                                    if (hiddenApps.isEmpty()) {
                                        Text(
                                            text = "No hidden apps — long-press any app in the drawer to hide it.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = QuicksilverColors.TextMuted,
                                            modifier = Modifier.padding(vertical = 4.dp)
                                        )
                                    } else {
                                        hiddenApps.forEachIndexed { idx, app ->
                                            if (idx > 0) CardItemDivider()
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    AppGlyph(
                                                        drawable = app.icon,
                                                        label = app.label,
                                                        iconColorMode = settings.iconColorMode,
                                                        size = 20.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = app.label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        color = QuicksilverColors.TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                val pillShape = RoundedCornerShape(10.dp)
                                                Box(
                                                    modifier = Modifier
                                                        .clip(pillShape)
                                                        .background(
                                                            QuicksilverColors.CobaltPanel.copy(alpha = 0.55f),
                                                            pillShape
                                                        )
                                                        .border(1.dp, QuicksilverColors.ChromeMid, pillShape)
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onRestoreApp(app.componentKey)
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = "RESTORE",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = QuicksilverColors.CobaltIce
                                                    )
                                                }
                                            }
                                        }

                                        if (hiddenApps.size > 1) {
                                            CardItemDivider()
                                            val pillShape = RoundedCornerShape(10.dp)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(pillShape)
                                                    .background(
                                                        QuicksilverColors.CobaltGlow.copy(alpha = 0.45f),
                                                        pillShape
                                                    )
                                                    .border(1.dp, QuicksilverColors.ChromeHighlight, pillShape)
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onRestoreAllHiddenApps()
                                                    }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "RESTORE ALL APPS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = QuicksilverColors.ChromeHighlight
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            ConfigTab.SYSTEM -> {
                                SettingsSectionCard(title = "INTEGRATIONS & PERMISSIONS") {
                                    SettingActionRow(
                                        title = "Notification & media access",
                                        subtitle = if (mediaState.hasPermission) {
                                            "Listener active for Media HUD & alerts"
                                        } else {
                                            "Grant access for Media HUD & notifications"
                                        },
                                        actionLabel = if (mediaState.hasPermission) "ACTIVE" else "ENABLE",
                                        highlight = !mediaState.hasPermission,
                                        onClick = {
                                            try {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            } catch (_: Throwable) {
                                            }
                                        }
                                    )

                                    CardItemDivider()

                                    SettingActionRow(
                                        title = "Default home launcher",
                                        subtitle = "Set Quicksilver as your system Home app",
                                        actionLabel = "OPEN",
                                        highlight = false,
                                        onClick = {
                                            try {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_HOME_SETTINGS).apply {
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            } catch (_: Throwable) {
                                            }
                                        }
                                    )
                                }

                                // Subtle Version Footer
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "QUICKSILVER v${BuildConfig.VERSION_NAME} // GPL-3.0",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = QuicksilverColors.TextMuted.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardShape = RoundedCornerShape(14.dp)
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp
            ),
            color = QuicksilverColors.CobaltIce,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 7.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(QuicksilverColors.CobaltDeep.copy(alpha = 0.78f), cardShape)
                .border(1.dp, QuicksilverColors.DividerCobalt, cardShape)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            content = content
        )
    }
}

@Composable
private fun SelectablePillChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dotColor: Color? = null,
    useDotColorAsFill: Boolean = false
) {
    val shape = RoundedCornerShape(10.dp)
    val bgColor = when {
        useDotColorAsFill && dotColor != null && selected -> dotColor.copy(alpha = 0.90f)
        useDotColorAsFill && dotColor != null -> dotColor.copy(alpha = 0.34f)
        selected -> QuicksilverColors.CobaltGlow.copy(alpha = 0.78f)
        else -> QuicksilverColors.CobaltPanel.copy(alpha = 0.40f)
    }
    val borderColor = when {
        selected -> QuicksilverColors.ChromeHighlight
        useDotColorAsFill && dotColor != null -> dotColor.copy(alpha = 0.75f)
        else -> QuicksilverColors.DividerCobalt
    }
    val textColor = when {
        useDotColorAsFill && dotColor != null && selected -> {
            if (dotColor.luminance() > 0.52f) Color(0xFF141B38) else Color(0xFFF7FAFF)
        }
        useDotColorAsFill -> QuicksilverColors.TextPrimary
        selected -> QuicksilverColors.ChromeHighlight
        else -> QuicksilverColors.TextSecondary
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(bgColor, shape)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(0.8.dp, QuicksilverColors.ChromeHighlight, CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.4.sp
            ),
            color = textColor
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggle()
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = QuicksilverColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = QuicksilverColors.TextMuted
            )
        }
        NeoPillSwitch(checked = checked)
    }
}

@Composable
private fun NeoPillSwitch(checked: Boolean) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) QuicksilverColors.CobaltGlow else QuicksilverColors.CobaltPanel.copy(alpha = 0.45f),
        animationSpec = tween(180),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switchThumb"
    )
    val pillShape = RoundedCornerShape(12.dp)

    Box(
        modifier = Modifier
            .width(40.dp)
            .height(22.dp)
            .clip(pillShape)
            .background(trackColor, pillShape)
            .border(
                width = 1.dp,
                color = if (checked) QuicksilverColors.ChromeHighlight else QuicksilverColors.DividerCobalt,
                shape = pillShape
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(16.dp)
                .clip(CircleShape)
                .background(
                    if (checked) QuicksilverColors.ChromeHighlight else QuicksilverColors.ChromeMid
                )
        )
    }
}

@Composable
private fun SettingActionRow(
    title: String,
    subtitle: String,
    actionLabel: String,
    highlight: Boolean,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = QuicksilverColors.TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = QuicksilverColors.TextMuted
            )
        }
        Box(
            modifier = Modifier
                .clip(pillShape)
                .background(
                    if (highlight) QuicksilverColors.CobaltGlow.copy(alpha = 0.55f)
                    else QuicksilverColors.CobaltPanel.copy(alpha = 0.45f),
                    pillShape
                )
                .border(
                    width = 1.dp,
                    color = if (highlight) QuicksilverColors.AccentFocus else QuicksilverColors.ChromeMid,
                    shape = pillShape
                )
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlight) QuicksilverColors.AccentFocus else QuicksilverColors.CobaltIce
            )
        }
    }
}

@Composable
private fun SquareColorPicker(
    hue: Float,
    saturation: Float,
    value: Float,
    onColorChange: (Float, Float, Float) -> Unit
) {
    val latestHue by rememberUpdatedState(hue.coerceIn(0f, 360f))
    val latestSat by rememberUpdatedState(saturation.coerceIn(0f, 1f))
    val latestVal by rememberUpdatedState(value.coerceIn(0.15f, 1f))
    val latestOnChange by rememberUpdatedState(onColorChange)

    var squareSize by remember { mutableStateOf(IntSize(1, 1)) }
    var hueBarWidth by remember { mutableIntStateOf(1) }

    val pureHueColor = Color.hsv(latestHue, 1f, 1f)
    val selectedColor = Color.hsv(latestHue, latestSat, latestVal)
    val hexString = remember(selectedColor) {
        String.format("#%06X", 0xFFFFFF and selectedColor.toArgb())
    }

    val spectrumColors = remember {
        listOf(
            Color.hsv(0f, 1f, 1f),
            Color.hsv(60f, 1f, 1f),
            Color.hsv(120f, 1f, 1f),
            Color.hsv(180f, 1f, 1f),
            Color.hsv(240f, 1f, 1f),
            Color.hsv(300f, 1f, 1f),
            Color.hsv(360f, 1f, 1f)
        )
    }

    val squareShape = RoundedCornerShape(12.dp)
    val pillShape = RoundedCornerShape(10.dp)

    fun updateFromSquare(offset: Offset) {
        val w = squareSize.width.coerceAtLeast(1).toFloat()
        val h = squareSize.height.coerceAtLeast(1).toFloat()
        val s = (offset.x / w).coerceIn(0f, 1f)
        val v = (1f - (offset.y / h)).coerceIn(0.15f, 1f)
        latestOnChange(latestHue, s, v)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 2D Saturation-Value Square
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .clip(squareShape)
                .border(1.dp, QuicksilverColors.ChromeMid.copy(alpha = 0.8f), squareShape)
                .onSizeChanged { squareSize = it }
                .pointerInput(Unit) {
                    detectTapGestures { offset -> updateFromSquare(offset) }
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        updateFromSquare(change.position)
                    }
                }
        ) {
            // Saturation gradient: white -> pure hue
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.White, pureHueColor)
                )
            )
            // Value gradient: transparent -> black
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black)
                )
            )

            // Chrome reticle at active (saturation, 1 - value)
            val cx = latestSat * size.width
            val cy = (1f - latestVal) * size.height
            drawCircle(
                color = QuicksilverColors.OledCanvas.copy(alpha = 0.65f),
                radius = 9.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = QuicksilverColors.ChromeHighlight,
                radius = 7.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Hue Bar + Live Swatch & Hex Readout
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(selectedColor)
                    .border(1.5.dp, QuicksilverColors.ChromeHighlight, CircleShape)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(20.dp)
                    .clip(pillShape)
                    .background(Brush.horizontalGradient(spectrumColors), pillShape)
                    .border(1.dp, QuicksilverColors.ChromeMid, pillShape)
                    .onSizeChanged { hueBarWidth = it.width.coerceAtLeast(1) }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / hueBarWidth.toFloat()).coerceIn(0f, 1f)
                            latestOnChange(frac * 360f, latestSat, latestVal)
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / hueBarWidth.toFloat()).coerceIn(0f, 1f)
                            latestOnChange(frac * 360f, latestSat, latestVal)
                        }
                    }
            )

            Text(
                text = hexString,
                style = MaterialTheme.typography.labelSmall,
                color = QuicksilverColors.CobaltIce,
                modifier = Modifier.width(56.dp)
            )
        }
    }
}

@Composable
private fun SavedColorChip(
    saved: SavedCustomColor,
    onSelect: () -> Unit,
    onDelete: () -> Unit
) {
    val chipShape = RoundedCornerShape(10.dp)
    val swatchColor = Color.hsv(saved.hue, saved.saturation, saved.value)
    Row(
        modifier = Modifier
            .clip(chipShape)
            .background(QuicksilverColors.CobaltPanel.copy(alpha = 0.45f), chipShape)
            .border(1.dp, QuicksilverColors.DividerCobalt, chipShape)
            .clickable(onClick = onSelect)
            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(0.8.dp, QuicksilverColors.ChromeHighlight, CircleShape)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = saved.name.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = QuicksilverColors.TextPrimary
        )
        Spacer(modifier = Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(16.dp)
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            CloseGlyphIcon(size = 8.dp, tint = QuicksilverColors.TextMuted)
        }
    }
}

@Composable
private fun CardItemDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(1.dp)
            .background(QuicksilverColors.DividerCobalt.copy(alpha = 0.55f))
    )
}
