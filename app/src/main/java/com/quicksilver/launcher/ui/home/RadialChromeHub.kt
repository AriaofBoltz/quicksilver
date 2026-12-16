package com.quicksilver.launcher.ui.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.ui.components.AppGlyph
import com.quicksilver.launcher.ui.components.SearchGlyphIcon
import com.quicksilver.launcher.ui.components.drawCoreCaustics
import com.quicksilver.launcher.ui.components.rememberCausticsHandle
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Quicksilver's signature centerpiece: the Radial Chrome Hub.
 * - Echoes Kaolla2's metallic circular core with a brushed silver outer bezel & glossy cobalt center orb.
 * - 6 or 8 favorite slots positioned around the chrome ring.
 * - Supports direct tap, long-press to assign/edit, and thumb-flick from the center core.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RadialChromeHub(
    radialApps: List<AppInfo?>,
    iconColorMode: IconColorMode,
    onLaunchApp: (AppInfo) -> Unit,
    onEditSlot: (Int) -> Unit,
    onCenterCoreTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slotCount = radialApps.size.coerceIn(6, 8)
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val hubDiameter = 304.dp
    val ringRadiusDp = 108.dp
    val coreDiameter = 92.dp
    val slotSize = 58.dp

    val ringRadiusPx = with(density) { ringRadiusDp.toPx() }
    val coreRadiusPx = with(density) { (coreDiameter / 2).toPx() }

    var flickTargetSlot by remember { mutableIntStateOf(-1) }
    var isFlicking by remember { mutableStateOf(false) }
    var lastTargetAngleRad by remember { mutableFloatStateOf((-PI / 2.0).toFloat()) }

    if (flickTargetSlot in 0 until slotCount) {
        lastTargetAngleRad = ((-PI / 2.0) + (2.0 * PI * flickTargetSlot / slotCount)).toFloat()
    }

    val causticIntensity by animateFloatAsState(
        targetValue = if (flickTargetSlot >= 0) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "causticIntensity"
    )

    var causticTime by remember { mutableFloatStateOf(0f) }
    val causticsHandle = rememberCausticsHandle()

    // Drive the caustic frame clock only while an app is highlighted or fading out (0% idle cost)
    LaunchedEffect(causticIntensity > 0.005f) {
        if (causticIntensity > 0.005f) {
            var startNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (startNanos == 0L) startNanos = frameNanos
                    causticTime = (frameNanos - startNanos) / 1_000_000_000f
                }
            }
        }
    }

    val coreScale by animateFloatAsState(
        targetValue = if (isFlicking) 0.93f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "coreScale"
    )

    Box(
        modifier = modifier.size(hubDiameter),
        contentAlignment = Alignment.Center
    ) {
            // 1. Hardware-accelerated Chrome Ring & Cobalt Track Canvas
            Canvas(modifier = Modifier.size(hubDiameter)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.485f
                val trackR = ringRadiusPx
                val innerBezelR = coreRadiusPx + 7.dp.toPx()

                // Soft ambient dark halo for contrast over bright wallpapers
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            QuicksilverColors.CobaltDeep.copy(alpha = 0.72f),
                            QuicksilverColors.CobaltDeep.copy(alpha = 0.40f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = outerR * 1.05f
                    ),
                    radius = outerR * 1.05f,
                    center = center
                )

                // Outer metallic brushed chrome rim
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            QuicksilverColors.ChromeHighlight,
                            QuicksilverColors.ChromeBright,
                            QuicksilverColors.ChromeShadow,
                            QuicksilverColors.ChromeBright
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height)
                    ),
                    radius = outerR,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )

                // Subtle cardinal chrome ticks (N/E/S/W) echoing Kaolla2's precision dial
                val tickLen = 9.dp.toPx()
                for (deg in listOf(0, 90, 180, 270)) {
                    val rad = Math.toRadians(deg.toDouble())
                    val start = Offset(
                        center.x + ((outerR - tickLen) * cos(rad)).toFloat(),
                        center.y + ((outerR - tickLen) * sin(rad)).toFloat()
                    )
                    val end = Offset(
                        center.x + ((outerR + 2.dp.toPx()) * cos(rad)).toFloat(),
                        center.y + ((outerR + 2.dp.toPx()) * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = QuicksilverColors.ChromeHighlight,
                        start = start,
                        end = end,
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Square
                    )
                }

                // Mid cobalt orbit track
                drawCircle(
                    color = QuicksilverColors.CobaltPanel.copy(alpha = 0.58f),
                    radius = trackR,
                    center = center,
                    style = Stroke(width = 46.dp.toPx())
                )
                drawCircle(
                    color = QuicksilverColors.CobaltSpecular.copy(alpha = 0.35f),
                    radius = trackR + 23.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = QuicksilverColors.ChromeDarkEdge.copy(alpha = 0.85f),
                    radius = trackR - 23.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Active flick slice highlight arc
                if (flickTargetSlot in 0 until slotCount) {
                    val stepDeg = 360f / slotCount
                    val centerAngle = -90f + flickTargetSlot * stepDeg
                    val arcDiameter = trackR * 2f
                    drawArc(
                        color = QuicksilverColors.CobaltGlow.copy(alpha = 0.65f),
                        startAngle = centerAngle - stepDeg * 0.42f,
                        sweepAngle = stepDeg * 0.84f,
                        useCenter = false,
                        topLeft = Offset(center.x - trackR, center.y - trackR),
                        size = Size(arcDiameter, arcDiameter),
                        style = Stroke(width = 44.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }

                // Inner chrome bezel collar around center core
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            QuicksilverColors.ChromeHighlight,
                            QuicksilverColors.ChromeMid,
                            QuicksilverColors.ChromeShadow,
                            QuicksilverColors.ChromeHighlight
                        ),
                        start = Offset(center.x - innerBezelR, center.y - innerBezelR),
                        end = Offset(center.x + innerBezelR, center.y + innerBezelR)
                    ),
                    radius = innerBezelR,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
            }

            // 2. Radial Favorite Slots
            for (index in 0 until slotCount) {
                val angleRad = (-PI / 2.0) + (2.0 * PI * index / slotCount)
                val offsetX = (ringRadiusPx * cos(angleRad)).roundToInt()
                val offsetY = (ringRadiusPx * sin(angleRad)).roundToInt()
                val app = radialApps.getOrNull(index)
                val isTargeted = flickTargetSlot == index

                val slotScale by animateFloatAsState(
                    targetValue = if (isTargeted) 1.18f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "slotScale_$index"
                )
                val slotCausticIntensity by animateFloatAsState(
                    targetValue = if (isTargeted) 1f else 0f,
                    animationSpec = tween(durationMillis = 200),
                    label = "slotCaustic_$index"
                )
                val slotCausticsHandle = rememberCausticsHandle()

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .scale(slotScale)
                        .size(slotSize)
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (app != null) {
                                    onLaunchApp(app)
                                } else {
                                    onEditSlot(index)
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onEditSlot(index)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Slot chrome-cobalt socket
                    Canvas(modifier = Modifier.size(slotSize)) {
                        val r = size.minDimension / 2f
                        drawCircle(
                            brush = Brush.verticalGradient(
                                colors = if (isTargeted) {
                                    listOf(QuicksilverColors.CobaltGlow, QuicksilverColors.CobaltPanel)
                                } else {
                                    listOf(
                                        QuicksilverColors.CobaltPanel.copy(alpha = 0.92f),
                                        QuicksilverColors.CobaltDeep.copy(alpha = 0.96f)
                                    )
                                }
                            ),
                            radius = r - 2.dp.toPx()
                        )
                        drawCoreCaustics(
                            handle = slotCausticsHandle,
                            timeSec = causticTime,
                            intensity = slotCausticIntensity,
                            targetAngleRad = angleRad.toFloat(),
                            radius = r - 2.dp.toPx()
                        )
                        drawCircle(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    QuicksilverColors.ChromeHighlight,
                                    QuicksilverColors.ChromeMid,
                                    QuicksilverColors.ChromeShadow
                                )
                            ),
                            radius = r - 1.5.dp.toPx(),
                            style = Stroke(width = if (isTargeted) 2.2.dp.toPx() else 1.5.dp.toPx())
                        )
                    }

                    if (app != null) {
                        AppGlyph(
                            drawable = app.icon,
                            label = app.label,
                            iconColorMode = iconColorMode,
                            size = 28.dp
                        )
                    } else {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.titleMedium,
                            color = QuicksilverColors.CobaltIce.copy(alpha = 0.65f)
                        )
                    }
                }
            }

            // 3. Glossy Cobalt Center Core (Tap = Search, Drag outward = Flick-Launch)
            Box(
                modifier = Modifier
                    .scale(coreScale)
                    .size(coreDiameter)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCenterCoreTap()
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCenterCoreTap()
                        }
                    )
                    .pointerInput(slotCount, radialApps) {
                        var dragAccum = Offset.Zero
                        val activationThreshold = coreRadiusPx * 0.72f
                        detectDragGestures(
                            onDragStart = {
                                dragAccum = Offset.Zero
                                isFlicking = true
                                flickTargetSlot = -1
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                dragAccum += dragAmount
                                val dist = hypot(dragAccum.x, dragAccum.y)
                                val newSlot = if (dist >= activationThreshold) {
                                    angleToSlotIndex(dragAccum.x, dragAccum.y, slotCount)
                                } else {
                                    -1
                                }
                                if (newSlot != flickTargetSlot) {
                                    flickTargetSlot = newSlot
                                    if (newSlot >= 0) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            onDragEnd = {
                                val target = flickTargetSlot
                                isFlicking = false
                                flickTargetSlot = -1
                                if (target in 0 until slotCount) {
                                    val chosen = radialApps.getOrNull(target)
                                    if (chosen != null) {
                                        onLaunchApp(chosen)
                                    } else {
                                        onEditSlot(target)
                                    }
                                }
                            },
                            onDragCancel = {
                                isFlicking = false
                                flickTargetSlot = -1
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(coreDiameter)) {
                    val r = size.minDimension / 2f
                    // Deep glossy cobalt orb
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                QuicksilverColors.CobaltGlow,
                                QuicksilverColors.CobaltPanel,
                                QuicksilverColors.CobaltDeep
                            ),
                            center = Offset(r * 0.85f, r * 0.75f),
                            radius = r * 1.15f
                        ),
                        radius = r
                    )
                    // Animated liquid-cobalt water caustics when an app slot is highlighted
                    drawCoreCaustics(
                        handle = causticsHandle,
                        timeSec = causticTime,
                        intensity = causticIntensity,
                        targetAngleRad = lastTargetAngleRad,
                        radius = r
                    )
                    // Specular liquid-chrome highlight arc on upper-left
                    drawArc(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                QuicksilverColors.CobaltSpecular.copy(alpha = 0.55f),
                                Color.Transparent
                            )
                        ),
                        startAngle = 205f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(r * 0.18f, r * 0.14f),
                        size = Size(r * 1.64f, r * 1.64f),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                SearchGlyphIcon(
                    size = 24.dp,
                    tint = QuicksilverColors.ChromeHighlight
                )
            }
        }
    }

private fun angleToSlotIndex(dx: Float, dy: Float, slotCount: Int): Int {
    // 0 degrees at top (-90 deg in screen coordinates), proceeding clockwise
    var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())) + 90.0
    if (deg < 0) deg += 360.0
    val step = 360.0 / slotCount
    return (((deg + step / 2.0) % 360.0) / step).toInt().coerceIn(0, slotCount - 1)
}
