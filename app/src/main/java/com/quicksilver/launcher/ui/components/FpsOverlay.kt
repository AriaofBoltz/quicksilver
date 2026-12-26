package com.quicksilver.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Lightweight diagnostic FPS & frame-time overlay driven by [withFrameNanos].
 */
@Composable
fun FpsOverlay(modifier: Modifier = Modifier) {
    var fps by remember { mutableIntStateOf(0) }
    var frameMs by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastReportNanos = 0L
        var framesSinceReport = 0
        while (true) {
            withFrameNanos { frameTimeNanos ->
                if (lastReportNanos == 0L) {
                    lastReportNanos = frameTimeNanos
                    framesSinceReport = 0
                    return@withFrameNanos
                }
                framesSinceReport++
                val elapsedNanos = frameTimeNanos - lastReportNanos
                if (elapsedNanos >= 300_000_000L) {
                    val elapsedSec = elapsedNanos / 1_000_000_000.0
                    fps = (framesSinceReport / elapsedSec).roundToInt()
                    frameMs = ((elapsedNanos / framesSinceReport.toDouble()) / 1_000_000.0).toFloat()
                    lastReportNanos = frameTimeNanos
                    framesSinceReport = 0
                }
            }
        }
    }

    val statusColor = when {
        fps == 0 -> QuicksilverColors.CobaltIce
        fps >= 50 -> Color(0xFF7CF5A6)
        fps >= 30 -> QuicksilverColors.AccentFocus
        else -> Color(0xFFFF7A7A)
    }

    val shape = RoundedCornerShape(8.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(QuicksilverColors.OledCanvas.copy(alpha = 0.82f), shape)
            .border(1.dp, statusColor.copy(alpha = 0.55f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(statusColor)
        )
        Text(
            text = if (fps > 0) {
                String.format(Locale.US, "%d FPS · %.1fms", fps, frameMs)
            } else {
                "-- FPS"
            },
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            color = statusColor
        )
    }
}
