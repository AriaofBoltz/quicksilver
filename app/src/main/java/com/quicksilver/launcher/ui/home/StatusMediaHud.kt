package com.quicksilver.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.model.MediaState
import com.quicksilver.launcher.ui.components.ChamferedCobaltPanel
import com.quicksilver.launcher.ui.components.PauseIcon
import com.quicksilver.launcher.ui.components.PlayIcon
import com.quicksilver.launcher.ui.components.SettingsGlyphIcon
import com.quicksilver.launcher.ui.components.SkipNextIcon
import com.quicksilver.launcher.ui.components.SkipPrevIcon
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Compact Neo-Y2K top status HUD with seamless Winamp-inspired Inline Media HUD
 * that appears automatically when audio/media is active.
 */
@Composable
fun StatusMediaHud(
    mediaState: MediaState,
    onPlayPause: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenMediaApp: () -> Unit,
    onOpenSettings: () -> Unit,
    isVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    var timeText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFormat = SimpleDateFormat("EEE // MMM dd", Locale.getDefault())
        while (true) {
            val now = Date()
            timeText = timeFormat.format(now)
            dateText = dateFormat.format(now).uppercase(Locale.getDefault())
            delay(15_000L)
        }
    }

    ChamferedCobaltPanel(
        modifier = modifier.fillMaxWidth(),
        topStartChamfer = 12.dp,
        topEndChamfer = 12.dp,
        bottomEndChamfer = 16.dp,
        bottomStartChamfer = 16.dp,
        bezelWidth = 2.dp,
        panelAlpha = 0.86f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Primary Clock + System Telemetry Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = timeText.ifEmpty { "--:--" },
                        style = MaterialTheme.typography.displaySmall
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.labelSmall,
                        color = QuicksilverColors.CobaltIce,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenSettings()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    SettingsGlyphIcon(size = 18.dp, tint = QuicksilverColors.ChromeBright)
                }
            }

            // Winamp-inspired Inline Media HUD (only expands when media is active)
            AnimatedVisibility(
                visible = mediaState.hasActiveSession,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(QuicksilverColors.DividerCobalt)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenMediaApp() }
                                .padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MiniSpectrumBars(
                                isPlaying = mediaState.isPlaying,
                                isVisible = isVisible
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = mediaState.tickerLine.uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelSmall,
                                color = QuicksilverColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipPrev()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                SkipPrevIcon(size = 14.dp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onPlayPause()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (mediaState.isPlaying) {
                                    PauseIcon(size = 15.dp, tint = QuicksilverColors.ChromeHighlight)
                                } else {
                                    PlayIcon(size = 15.dp, tint = QuicksilverColors.ChromeHighlight)
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSkipNext()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                SkipNextIcon(size = 14.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Subtle 4-bar Neo-Y2K LCD equalizer nod to Kaolla2's left-wing visualizer.
 */
@Composable
private fun MiniSpectrumBars(
    isPlaying: Boolean,
    isVisible: Boolean = true,
    modifier: Modifier = Modifier
) {
    val phase = if (isPlaying && isVisible) {
        val transition = rememberInfiniteTransition(label = "eq")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.283185f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "eqPhase"
        )
        animatedPhase
    } else {
        0f
    }

    Canvas(modifier = modifier.size(width = 16.dp, height = 12.dp)) {
        val barCount = 4
        val gap = 2.dp.toPx()
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val factor = if (isPlaying && isVisible) {
                0.28f + 0.68f * ((kotlin.math.sin(phase + i * 1.4f) + 1f) * 0.5f)
            } else {
                0.22f
            }
            val barH = size.height * factor
            drawRect(
                color = if (isPlaying) QuicksilverColors.CobaltIce else QuicksilverColors.TextMuted,
                topLeft = Offset(x = i * (barW + gap), y = size.height - barH),
                size = Size(width = barW, height = barH)
            )
        }
    }
}
