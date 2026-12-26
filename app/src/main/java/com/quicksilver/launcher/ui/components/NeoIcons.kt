package com.quicksilver.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.ui.theme.QuicksilverColors

/**
 * Lightweight geometric Canvas icons tailored to the Neo-Y2K Minimal aesthetic.
 * Avoids pulling in heavy Material icon packs to keep APK size and startup time minimal.
 */
@Composable
fun PlayIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = QuicksilverColors.TextPrimary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.14f)
            lineTo(w * 0.86f, h * 0.50f)
            lineTo(w * 0.24f, h * 0.86f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

@Composable
fun PauseIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = QuicksilverColors.TextPrimary
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barW = w * 0.24f
        val barH = h * 0.72f
        val top = h * 0.14f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.20f, top),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(2f, 2f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.56f, top),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
}

@Composable
fun SkipNextIcon(
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val tri = Path().apply {
            moveTo(w * 0.16f, h * 0.20f)
            lineTo(w * 0.66f, h * 0.50f)
            lineTo(w * 0.16f, h * 0.80f)
            close()
        }
        drawPath(path = tri, color = tint)
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.72f, h * 0.20f),
            size = Size(w * 0.14f, h * 0.60f)
        )
    }
}

@Composable
fun SkipPrevIcon(
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        drawRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.20f),
            size = Size(w * 0.14f, h * 0.60f)
        )
        val tri = Path().apply {
            moveTo(w * 0.84f, h * 0.20f)
            lineTo(w * 0.34f, h * 0.50f)
            lineTo(w * 0.84f, h * 0.80f)
            close()
        }
        drawPath(path = tri, color = tint)
    }
}

@Composable
fun SearchGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.TextPrimary
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = this.size.minDimension * 0.11f, cap = StrokeCap.Round)
        val radius = this.size.minDimension * 0.29f
        val center = Offset(this.size.width * 0.43f, this.size.height * 0.43f)
        drawCircle(color = tint, radius = radius, center = center, style = stroke)
        drawLine(
            color = tint,
            start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            end = Offset(this.size.width * 0.84f, this.size.height * 0.84f),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun SettingsGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(width = minOf(w, h) * 0.10f)
        // Minimal octagonal tech nut
        val cx = w / 2f
        val cy = h / 2f
        val r = minOf(w, h) * 0.36f
        val path = Path()
        for (i in 0 until 8) {
            val angle = Math.toRadians((i * 45.0) + 22.5)
            val x = cx + (r * kotlin.math.cos(angle)).toFloat()
            val y = cy + (r * kotlin.math.sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path = path, color = tint, style = stroke)
        drawCircle(color = tint, radius = r * 0.34f, center = Offset(cx, cy), style = stroke)
    }
}

@Composable
fun CloseGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = QuicksilverColors.TextOnChrome
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeW = this.size.minDimension * 0.14f
        val pad = this.size.minDimension * 0.22f
        drawLine(
            color = tint,
            start = Offset(pad, pad),
            end = Offset(this.size.width - pad, this.size.height - pad),
            strokeWidth = strokeW,
            cap = StrokeCap.Square
        )
        drawLine(
            color = tint,
            start = Offset(this.size.width - pad, pad),
            end = Offset(pad, this.size.height - pad),
            strokeWidth = strokeW,
            cap = StrokeCap.Square
        )
    }
}

@Composable
fun SunGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 15.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension / 2f
        val strokeW = this.size.minDimension * 0.11f

        // Core sun disc
        drawCircle(
            color = tint,
            radius = r * 0.40f,
            center = Offset(cx, cy)
        )

        // 8 crisp radiating rays
        val innerR = r * 0.60f
        val outerR = r * 0.94f
        for (i in 0 until 8) {
            val rad = Math.toRadians(i * 45.0)
            val cosA = kotlin.math.cos(rad).toFloat()
            val sinA = kotlin.math.sin(rad).toFloat()
            drawLine(
                color = tint,
                start = Offset(cx + innerR * cosA, cy + innerR * sinA),
                end = Offset(cx + outerR * cosA, cy + outerR * sinA),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun TorchGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = this.size.minDimension * 0.10f

        // Crisp lightning / beam emblem
        val bolt = Path().apply {
            moveTo(w * 0.56f, h * 0.08f)
            lineTo(w * 0.22f, h * 0.54f)
            lineTo(w * 0.48f, h * 0.54f)
            lineTo(w * 0.42f, h * 0.92f)
            lineTo(w * 0.78f, h * 0.44f)
            lineTo(w * 0.52f, h * 0.44f)
            close()
        }
        drawPath(path = bolt, color = tint)
        drawPath(path = bolt, color = tint, style = Stroke(width = strokeW * 0.4f))
    }
}

@Composable
fun WifiGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.CobaltIce,
    connected: Boolean = true
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = this.size.minDimension * 0.11f
        val cx = w * 0.50f
        val cy = h * 0.78f

        // Base dot
        drawCircle(color = tint, radius = strokeW * 0.75f, center = Offset(cx, cy))

        // 2 concentric Wi-Fi arcs
        val radii = listOf(w * 0.24f, w * 0.42f)
        for (rad in radii) {
            drawArc(
                color = tint,
                startAngle = 225f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(cx - rad, cy - rad),
                size = Size(rad * 2f, rad * 2f),
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }

        if (!connected) {
            drawLine(
                color = tint,
                start = Offset(w * 0.18f, h * 0.18f),
                end = Offset(w * 0.82f, h * 0.82f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun SoundGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.CobaltIce,
    muted: Boolean = false,
    vibrate: Boolean = false
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = this.size.minDimension * 0.10f

        // Speaker cone
        val speaker = Path().apply {
            moveTo(w * 0.14f, h * 0.38f)
            lineTo(w * 0.34f, h * 0.38f)
            lineTo(w * 0.54f, h * 0.20f)
            lineTo(w * 0.54f, h * 0.80f)
            lineTo(w * 0.34f, h * 0.62f)
            lineTo(w * 0.14f, h * 0.62f)
            close()
        }
        drawPath(path = speaker, color = tint)

        when {
            muted -> {
                drawLine(
                    color = tint,
                    start = Offset(w * 0.66f, h * 0.36f),
                    end = Offset(w * 0.88f, h * 0.64f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.88f, h * 0.36f),
                    end = Offset(w * 0.66f, h * 0.64f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            vibrate -> {
                drawLine(
                    color = tint,
                    start = Offset(w * 0.68f, h * 0.32f),
                    end = Offset(w * 0.68f, h * 0.68f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.82f, h * 0.24f),
                    end = Offset(w * 0.82f, h * 0.76f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            else -> {
                drawArc(
                    color = tint,
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.44f, h * 0.30f),
                    size = Size(w * 0.28f, h * 0.40f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
                drawArc(
                    color = tint,
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.48f, h * 0.18f),
                    size = Size(w * 0.40f, h * 0.64f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun BluetoothGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = this.size.minDimension * 0.10f

        val rune = Path().apply {
            moveTo(w * 0.28f, h * 0.30f)
            lineTo(w * 0.72f, h * 0.70f)
            lineTo(w * 0.50f, h * 0.88f)
            lineTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.72f, h * 0.30f)
            lineTo(w * 0.28f, h * 0.70f)
        }
        drawPath(
            path = rune,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun CellularGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.CobaltIce,
    enabled: Boolean = true
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val barCount = 4
        val gap = w * 0.08f
        val barW = (w * 0.72f - gap * (barCount - 1)) / barCount
        val startX = w * 0.14f
        val baseY = h * 0.84f

        for (i in 0 until barCount) {
            val frac = 0.24f + i * 0.18f
            val barH = h * frac
            drawRect(
                color = tint,
                topLeft = Offset(startX + i * (barW + gap), baseY - barH),
                size = Size(barW, barH)
            )
        }

        if (!enabled) {
            drawLine(
                color = tint,
                start = Offset(w * 0.16f, h * 0.16f),
                end = Offset(w * 0.84f, h * 0.84f),
                strokeWidth = this.size.minDimension * 0.10f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun InfoGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = this.size.minDimension * 0.10f

        drawCircle(
            color = tint,
            radius = this.size.minDimension * 0.38f,
            center = Offset(w * 0.50f, h * 0.50f),
            style = Stroke(width = strokeW)
        )
        drawCircle(
            color = tint,
            radius = strokeW * 0.65f,
            center = Offset(w * 0.50f, h * 0.32f)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.46f),
            end = Offset(w * 0.50f, h * 0.70f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun HideGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = this.size.minDimension * 0.10f

        val eyePath = Path().apply {
            moveTo(w * 0.12f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.18f, w * 0.88f, h * 0.50f)
            quadraticTo(w * 0.50f, h * 0.82f, w * 0.12f, h * 0.50f)
        }
        drawPath(
            path = eyePath,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        drawCircle(
            color = tint,
            radius = this.size.minDimension * 0.11f,
            center = Offset(w * 0.50f, h * 0.50f)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.20f, h * 0.82f),
            end = Offset(w * 0.80f, h * 0.18f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun UninstallGlyphIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = QuicksilverColors.CobaltIce
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val strokeW = this.size.minDimension * 0.10f

        // Lid
        drawLine(
            color = tint,
            start = Offset(w * 0.18f, h * 0.26f),
            end = Offset(w * 0.82f, h * 0.26f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.38f, h * 0.14f),
            end = Offset(w * 0.62f, h * 0.14f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )
        // Can body
        val body = Path().apply {
            moveTo(w * 0.26f, h * 0.26f)
            lineTo(w * 0.32f, h * 0.84f)
            lineTo(w * 0.68f, h * 0.84f)
            lineTo(w * 0.74f, h * 0.26f)
        }
        drawPath(
            path = body,
            color = tint,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        // Inner vertical ribs
        drawLine(
            color = tint,
            start = Offset(w * 0.43f, h * 0.42f),
            end = Offset(w * 0.45f, h * 0.70f),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.57f, h * 0.42f),
            end = Offset(w * 0.55f, h * 0.70f),
            strokeWidth = strokeW * 0.85f,
            cap = StrokeCap.Round
        )
    }
}
