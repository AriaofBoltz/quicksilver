package com.quicksilver.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.model.NetworkKind
import com.quicksilver.launcher.model.RingerState
import com.quicksilver.launcher.model.SystemStatusState
import com.quicksilver.launcher.ui.components.SunGlyphIcon
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Slim Neo-Y2K custom status bar replacing Android's hidden system status bar.
 * Displays live time, network state, ringer/torch flags, and battery telemetry.
 * Tapping opens Quicksilver's Quick Access Shade.
 */
@Composable
fun QuicksilverStatusBar(
    systemStatus: SystemStatusState,
    notificationCount: Int,
    onOpenQuickAccess: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 28.dp
) {
    val haptic = LocalHapticFeedback.current
    var clockText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000L)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenQuickAccess()
            }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Status pip + compact clock
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (systemStatus.networkKind == NetworkKind.OFFLINE) {
                            QuicksilverColors.TextMuted
                        } else {
                            QuicksilverColors.CobaltSpecular
                        }
                    )
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = clockText.ifEmpty { "--:--" },
                style = MaterialTheme.typography.labelSmall,
                color = QuicksilverColors.ChromeHighlight
            )
            if (notificationCount > 0) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(QuicksilverColors.AccentFocus)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = notificationCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = QuicksilverColors.AccentFocus
                )
            }
        }

        // Right: Telemetry flags + mini segmented battery meter
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (systemStatus.isTorchOn) {
                Text(
                    text = "LIT",
                    style = MaterialTheme.typography.labelSmall,
                    color = QuicksilverColors.AccentFocus
                )
            }

            if (systemStatus.ringerState != RingerState.RING) {
                Text(
                    text = systemStatus.ringerState.tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = QuicksilverColors.TextSecondary
                )
            }

            if (systemStatus.networkKind == NetworkKind.WIFI) {
                Text(
                    text = "WIFI",
                    style = MaterialTheme.typography.labelSmall,
                    color = QuicksilverColors.CobaltIce
                )
            }

            Text(
                text = systemStatus.cellularTag,
                style = MaterialTheme.typography.labelSmall,
                color = if (systemStatus.cellularTag == ":(") {
                    QuicksilverColors.TextMuted
                } else {
                    QuicksilverColors.CobaltIce
                }
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                SunGlyphIcon(
                    size = 13.dp,
                    tint = when {
                        systemStatus.isCharging -> QuicksilverColors.AccentFocus
                        systemStatus.batteryPercent <= 15 -> QuicksilverColors.AccentFocus.copy(alpha = 0.85f)
                        else -> QuicksilverColors.CobaltIce
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (systemStatus.isCharging) {
                        "+${systemStatus.batteryPercent}%"
                    } else {
                        "${systemStatus.batteryPercent}%"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (systemStatus.isCharging) {
                        QuicksilverColors.AccentFocus
                    } else {
                        QuicksilverColors.ChromeBright
                    }
                )
            }
        }
    }
}
