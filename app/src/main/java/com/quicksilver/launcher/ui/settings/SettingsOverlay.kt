package com.quicksilver.launcher.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.model.BackdropMode
import com.quicksilver.launcher.model.LauncherSettings
import com.quicksilver.launcher.model.MediaState
import com.quicksilver.launcher.model.ThemePreset
import com.quicksilver.launcher.ui.components.ChamferedCobaltPanel
import com.quicksilver.launcher.ui.components.CloseGlyphIcon
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import kotlin.math.roundToInt

@Composable
fun SettingsOverlay(
    settings: LauncherSettings,
    isDarkModeActive: Boolean,
    mediaState: MediaState,
    onBackdropModeChange: (BackdropMode) -> Unit,
    onThemePresetChange: (ThemePreset) -> Unit,
    onCustomColorHueChange: (Float) -> Unit,
    onDarkModeChange: (Boolean) -> Unit,
    onAutoDarkModeScheduleChange: (Boolean) -> Unit,
    onMonochromeIconsChange: (Boolean) -> Unit,
    onShowDrawerIconsChange: (Boolean) -> Unit,
    onAutoLaunchChange: (Boolean) -> Unit,
    onRadialSlotCountChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QuicksilverColors.OledCanvas.copy(alpha = 0.72f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        ChamferedCobaltPanel(
            modifier = Modifier.fillMaxWidth(),
            topStartChamfer = 16.dp,
            topEndChamfer = 16.dp,
            bottomEndChamfer = 14.dp,
            bottomStartChamfer = 14.dp,
            panelAlpha = 0.96f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Chrome Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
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
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        CloseGlyphIcon(size = 12.dp, tint = QuicksilverColors.TextOnChrome)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Color Theme Selector
                    Text(
                        text = "COLOR THEME",
                        style = MaterialTheme.typography.labelSmall,
                        color = QuicksilverColors.TextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ThemePreset.entries.forEach { preset ->
                            SelectableChip(
                                text = preset.displayName,
                                selected = settings.themePreset == preset,
                                onClick = { onThemePresetChange(preset) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (settings.themePreset == ThemePreset.CUSTOM) {
                        CustomHuePicker(
                            hue = settings.customColorHue,
                            onHueChange = onCustomColorHueChange
                        )
                    }

                    // Backdrop Selector
                    Text(
                        text = "BACKDROP SURFACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = QuicksilverColors.TextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BackdropMode.entries.forEach { mode ->
                            val selected = settings.backdropMode == mode
                            SelectableChip(
                                text = when (mode) {
                                    BackdropMode.WALLPAPER_SCRIM -> "WALLPAPER"
                                    BackdropMode.STEEL_Y2K -> "STEEL Y2K"
                                    BackdropMode.OLED_DARK -> "OLED"
                                },
                                selected = selected,
                                onClick = { onBackdropModeChange(mode) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Radial Slot Count
                    Text(
                        text = "RADIAL CHROME SLOTS",
                        style = MaterialTheme.typography.labelSmall,
                        color = QuicksilverColors.TextMuted
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SelectableChip(
                            text = "6 SLOTS",
                            selected = settings.radialSlotCount == 6,
                            onClick = { onRadialSlotCountChange(6) },
                            modifier = Modifier.weight(1f)
                        )
                        SelectableChip(
                            text = "8 SLOTS",
                            selected = settings.radialSlotCount == 8,
                            onClick = { onRadialSlotCountChange(8) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    SectionDivider()

                    // Dark Mode & Auto Schedule
                    SettingToggleRow(
                        title = "DARK MODE",
                        subtitle = if (settings.autoDarkModeSchedule) {
                            if (isDarkModeActive) "Scheduled ON (19:00–21:00)"
                            else "Scheduled OFF until 19:00"
                        } else {
                            "Dimmed obsidian panels & gunmetal chrome"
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

                    SettingToggleRow(
                        title = "AUTO DARK (7PM – 9PM)",
                        subtitle = "Enable at 19:00 and disable at 21:00",
                        checked = settings.autoDarkModeSchedule,
                        onToggle = { onAutoDarkModeScheduleChange(!settings.autoDarkModeSchedule) }
                    )

                    SectionDivider()

                    // Toggles
                    SettingToggleRow(
                        title = "SILVER MONOCHROME ICONS",
                        subtitle = "Tint radial & drawer icons into chrome silver",
                        checked = settings.monochromeIcons,
                        onToggle = { onMonochromeIconsChange(!settings.monochromeIcons) }
                    )

                    SettingToggleRow(
                        title = "PLAYLIST DRAWER ICONS",
                        subtitle = "Show compact icons beside app names",
                        checked = settings.showDrawerIcons,
                        onToggle = { onShowDrawerIconsChange(!settings.showDrawerIcons) }
                    )

                    SettingToggleRow(
                        title = "INSTANT AUTO-LAUNCH",
                        subtitle = "Launch immediately when 1 search match remains",
                        checked = settings.autoLaunchSingleMatch,
                        onToggle = { onAutoLaunchChange(!settings.autoLaunchSingleMatch) }
                    )

                    SectionDivider()

                    // Inline Media HUD Permission Row
                    SettingActionRow(
                        title = "INLINE MEDIA HUD",
                        subtitle = if (mediaState.hasPermission) {
                            "Media session listener active"
                        } else {
                            "Grant notification access to display now-playing controls"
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

                    // Default Home App shortcut
                    SettingActionRow(
                        title = "DEFAULT HOME LAUNCHER",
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
            }
        }
    }
}

@Composable
private fun SelectableChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                if (selected) QuicksilverColors.CobaltGlow.copy(alpha = 0.72f)
                else QuicksilverColors.CobaltDeep.copy(alpha = 0.85f)
            )
            .border(
                width = 1.dp,
                color = if (selected) QuicksilverColors.ChromeHighlight else QuicksilverColors.DividerCobalt
            )
            .clickable { onClick() }
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) QuicksilverColors.ChromeHighlight else QuicksilverColors.TextSecondary
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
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
                .background(
                    if (checked) QuicksilverColors.CobaltGlow else QuicksilverColors.CobaltDeep
                )
                .border(
                    width = 1.dp,
                    color = if (checked) QuicksilverColors.ChromeHighlight else QuicksilverColors.DividerCobalt
                )
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (checked) "ON" else "OFF",
                style = MaterialTheme.typography.labelSmall,
                color = if (checked) QuicksilverColors.AccentFocus else QuicksilverColors.TextMuted
            )
        }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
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
                .background(QuicksilverColors.CobaltDeep)
                .border(
                    width = 1.dp,
                    color = if (highlight) QuicksilverColors.AccentFocus else QuicksilverColors.ChromeMid
                )
                .padding(horizontal = 10.dp, vertical = 5.dp)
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
private fun CustomHuePicker(
    hue: Float,
    onHueChange: (Float) -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val spectrumColors = remember {
        listOf(
            Color.hsv(0f, 0.85f, 0.95f),
            Color.hsv(60f, 0.85f, 0.95f),
            Color.hsv(120f, 0.85f, 0.95f),
            Color.hsv(180f, 0.85f, 0.95f),
            Color.hsv(240f, 0.85f, 0.95f),
            Color.hsv(300f, 0.85f, 0.95f),
            Color.hsv(360f, 0.85f, 0.95f)
        )
    }
    val pillShape = RoundedCornerShape(10.dp)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Color.hsv(hue.coerceIn(0f, 360f), 0.72f, 0.86f))
                .border(1.5.dp, QuicksilverColors.ChromeHighlight, CircleShape)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(20.dp)
                .clip(pillShape)
                .background(Brush.horizontalGradient(spectrumColors), pillShape)
                .border(1.dp, QuicksilverColors.ChromeMid, pillShape)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (offset.x / widthPx.toFloat()).coerceIn(0f, 1f)
                        onHueChange(frac * 360f)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val frac = (change.position.x / widthPx.toFloat()).coerceIn(0f, 1f)
                        onHueChange(frac * 360f)
                    }
                }
        )

        Text(
            text = "${hue.roundToInt()}°",
            style = MaterialTheme.typography.labelSmall,
            color = QuicksilverColors.CobaltIce,
            modifier = Modifier.width(36.dp)
        )
    }
}

@Composable
private fun SectionDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(QuicksilverColors.DividerCobalt)
    )
}
