package com.quicksilver.launcher.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.model.NotificationItem
import com.quicksilver.launcher.model.RingerState
import com.quicksilver.launcher.model.SystemStatusState
import com.quicksilver.launcher.ui.components.BluetoothGlyphIcon
import com.quicksilver.launcher.ui.components.CellularGlyphIcon
import com.quicksilver.launcher.ui.components.ChamferedCobaltPanel
import com.quicksilver.launcher.ui.components.CloseGlyphIcon
import com.quicksilver.launcher.ui.components.SettingsGlyphIcon
import com.quicksilver.launcher.ui.components.SoundGlyphIcon
import com.quicksilver.launcher.ui.components.SunGlyphIcon
import com.quicksilver.launcher.ui.components.TorchGlyphIcon
import com.quicksilver.launcher.ui.components.WifiGlyphIcon
import com.quicksilver.launcher.ui.components.drawCoreCaustics
import com.quicksilver.launcher.ui.components.rememberCausticsHandle
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import java.util.Calendar
import kotlin.math.roundToInt

/**
 * Kaolla2 Thinger–inspired Neo-Y2K Quick Access Shade.
 * Features 5 glossy chrome-and-cobalt toggle spheres with animated water caustics
 * when toggled ON, plus pill-shaped volume/brightness scrubbers.
 */
@Composable
fun QuickAccessShade(
    systemStatus: SystemStatusState,
    notifications: List<NotificationItem>,
    hasNotificationPermission: Boolean,
    iconColorMode: IconColorMode,
    showQuickAccess: Boolean,
    showNotifications: Boolean,
    respectSystemStatusBar: Boolean = false,
    onToggleFlashlight: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onCycleRingerMode: () -> Unit,
    onSetMediaVolume: (Float) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onOpenInternetPanel: () -> Unit,
    onOpenMobileDataPanel: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenLauncherSettings: () -> Unit,
    onOpenNotification: (NotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onGrantNotificationPermission: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    val anySphereActive = systemStatus.isTorchOn ||
        systemStatus.isWifiEnabled ||
        systemStatus.isMobileDataEnabled ||
        systemStatus.ringerState == RingerState.RING ||
        systemStatus.isBluetoothEnabled

    var causticTime by remember { mutableFloatStateOf(0f) }

    // Frame clock runs strictly while shade is visible and at least one sphere is active
    LaunchedEffect(anySphereActive) {
        if (anySphereActive) {
            var startNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (startNanos == 0L) startNanos = frameNanos
                    causticTime = (frameNanos - startNanos) / 1_000_000_000f
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(QuicksilverColors.OledCanvas.copy(alpha = 0.60f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose
            )
            .pointerInput(Unit) {
                var dragY = 0f
                detectVerticalDragGestures(
                    onDragStart = { dragY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragY += dragAmount
                        if (dragY < -80f) {
                            dragY = 0f
                            onClose()
                        }
                    }
                )
            }
            .then(
                if (respectSystemStatusBar) {
                    Modifier.windowInsetsPadding(
                        WindowInsets.statusBars.union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                } else {
                    Modifier.windowInsetsPadding(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showQuickAccess) {
            ChamferedCobaltPanel(
                modifier = Modifier.fillMaxWidth(),
                topStartChamfer = 14.dp,
                topEndChamfer = 14.dp,
                bottomEndChamfer = 18.dp,
                bottomStartChamfer = 18.dp,
                bezelWidth = 2.5.dp,
                panelAlpha = 0.95f
            ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Brushed-Chrome Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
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
                    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                    val motto = if (hour >= 18 || hour < 6) "CARPE NOCTEM" else "CARPE DIEM"
                    Text(
                        text = "QUICK ACCESS // $motto",
                        style = MaterialTheme.typography.titleSmall,
                        color = QuicksilverColors.TextOnChrome
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClose()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        CloseGlyphIcon(size = 11.dp, tint = QuicksilverColors.TextOnChrome)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 5 Glossy Caustic Toggle Spheres: Torch, Wi-Fi, Mobile Data, Sound, Bluetooth
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickAccessSphereTile(
                            active = systemStatus.isTorchOn,
                            causticTimeProvider = { causticTime },
                            flowAngleRad = -1.2f,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleFlashlight()
                            }
                        ) { tint ->
                            TorchGlyphIcon(size = 19.dp, tint = tint)
                        }

                        QuickAccessSphereTile(
                            active = systemStatus.isWifiEnabled,
                            causticTimeProvider = { causticTime },
                            flowAngleRad = -0.5f,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenInternetPanel()
                            }
                        ) { tint ->
                            WifiGlyphIcon(
                                size = 19.dp,
                                tint = tint,
                                connected = systemStatus.isWifiEnabled
                            )
                        }

                        QuickAccessSphereTile(
                            active = systemStatus.isMobileDataEnabled,
                            causticTimeProvider = { causticTime },
                            flowAngleRad = 0.2f,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenMobileDataPanel()
                            }
                        ) { tint ->
                            CellularGlyphIcon(
                                size = 18.dp,
                                tint = tint,
                                enabled = systemStatus.isMobileDataEnabled
                            )
                        }

                        QuickAccessSphereTile(
                            active = systemStatus.ringerState == RingerState.RING,
                            causticTimeProvider = { causticTime },
                            flowAngleRad = 0.9f,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCycleRingerMode()
                            }
                        ) { tint ->
                            SoundGlyphIcon(
                                size = 19.dp,
                                tint = tint,
                                muted = systemStatus.ringerState == RingerState.SILENT,
                                vibrate = systemStatus.ringerState == RingerState.VIBRATE
                            )
                        }

                        QuickAccessSphereTile(
                            active = systemStatus.isBluetoothEnabled,
                            causticTimeProvider = { causticTime },
                            flowAngleRad = 1.6f,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleBluetooth()
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenBluetoothSettings()
                            }
                        ) { tint ->
                            BluetoothGlyphIcon(size = 19.dp, tint = tint)
                        }
                    }

                    // Media Volume Scrubber
                    NeoScrubBar(
                        icon = {
                            SoundGlyphIcon(
                                size = 16.dp,
                                tint = QuicksilverColors.CobaltIce,
                                muted = systemStatus.mediaVolumeFraction <= 0.01f
                            )
                        },
                        fraction = systemStatus.mediaVolumeFraction,
                        badgeTextForFraction = { "${(it * 100).roundToInt()}%" },
                        onValueChange = onSetMediaVolume
                    )

                    // Screen Brightness Scrubber
                    NeoScrubBar(
                        icon = {
                            SunGlyphIcon(
                                size = 16.dp,
                                tint = if (systemStatus.canWriteBrightness) {
                                    QuicksilverColors.CobaltIce
                                } else {
                                    QuicksilverColors.AccentFocus
                                }
                            )
                        },
                        fraction = systemStatus.brightnessFraction,
                        badgeTextForFraction = {
                            if (systemStatus.canWriteBrightness) {
                                "${(it * 100).roundToInt()}%"
                            } else {
                                "GRANT"
                            }
                        },
                        highlightBadge = !systemStatus.canWriteBrightness,
                        onValueChange = onSetBrightness
                    )

                    // Footer System & Launcher Config Shortcuts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickFooterButton(
                            text = "SYSTEM",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenSystemSettings()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        QuickFooterButton(
                            text = "CONFIG",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClose()
                                onOpenLauncherSettings()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            }
            }

            if (showNotifications) {
                // Custom Neo-Y2K Notification Center directly beneath Quick Access
                NotificationCenterPanel(
                    notifications = notifications,
                    hasPermission = hasNotificationPermission,
                    iconColorMode = iconColorMode,
                    onOpenNotification = onOpenNotification,
                    onDismissNotification = onDismissNotification,
                    onClearAll = onClearAllNotifications,
                    onGrantPermission = onGrantNotificationPermission
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickAccessSphereTile(
    active: Boolean,
    causticTimeProvider: () -> Float,
    flowAngleRad: Float,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    icon: @Composable (Color) -> Unit
) {
    val causticIntensity by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "sphereCaustic"
    )
    val handle = rememberCausticsHandle()
    val tint = if (active) QuicksilverColors.ChromeHighlight else QuicksilverColors.CobaltIce.copy(alpha = 0.72f)
    val sphereSize = 48.dp

    Box(
        modifier = Modifier
            .size(sphereSize)
            .clip(CircleShape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(sphereSize)) {
            val r = size.minDimension / 2f
            val innerR = r - 1.5.dp.toPx()

            // Deep glossy cobalt sphere base
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (active) {
                        listOf(
                            QuicksilverColors.CobaltGlow,
                            QuicksilverColors.CobaltPanel,
                            QuicksilverColors.CobaltDeep
                        )
                    } else {
                        listOf(
                            QuicksilverColors.CobaltPanel.copy(alpha = 0.70f),
                            QuicksilverColors.CobaltDeep.copy(alpha = 0.96f)
                        )
                    },
                    center = Offset(r * 0.82f, r * 0.74f),
                    radius = r * 1.15f
                ),
                radius = innerR
            )

            // Animated liquid-cobalt water caustics when toggled ON
            drawCoreCaustics(
                handle = handle,
                timeSec = if (causticIntensity > 0.005f) causticTimeProvider() else 0f,
                intensity = causticIntensity,
                targetAngleRad = flowAngleRad,
                radius = innerR
            )

            // Subtle upper-left specular liquid highlight arc
            drawArc(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        QuicksilverColors.CobaltSpecular.copy(alpha = if (active) 0.55f else 0.25f),
                        Color.Transparent
                    )
                ),
                startAngle = 205f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = Offset(r * 0.20f, r * 0.16f),
                size = Size(r * 1.60f, r * 1.60f),
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
            )

            // Metallic brushed-chrome sphere rim
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        QuicksilverColors.ChromeHighlight,
                        QuicksilverColors.ChromeMid,
                        QuicksilverColors.ChromeShadow
                    )
                ),
                radius = r - 1.dp.toPx(),
                style = Stroke(width = if (active) 2.dp.toPx() else 1.2.dp.toPx())
            )
        }

        icon(tint)
    }
}

@Composable
private fun NeoScrubBar(
    icon: @Composable () -> Unit,
    fraction: Float,
    badgeTextForFraction: (Float) -> String,
    highlightBadge: Boolean = false,
    onValueChange: (Float) -> Unit
) {
    var widthPx by remember { mutableIntStateOf(1) }
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val clampedFraction = fraction.coerceIn(0f, 1f)
    val displayFraction = dragFraction ?: clampedFraction
    val density = LocalDensity.current
    val thumbRadiusPx = with(density) { 10.dp.toPx() }
    val groovePath = remember { Path() }

    fun fractionFromX(x: Float): Float {
        val usableWidth = (widthPx.toFloat() - thumbRadiusPx * 2f).coerceAtLeast(1f)
        return ((x - thumbRadiusPx) / usableWidth).coerceIn(0f, 1f)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(QuicksilverColors.CobaltDeep.copy(alpha = 0.85f), CircleShape)
                .border(1.dp, QuicksilverColors.DividerCobalt, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .weight(1f)
                .height(28.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val next = fractionFromX(offset.x)
                        dragFraction = null
                        currentOnValueChange(next)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val next = fractionFromX(offset.x)
                            dragFraction = next
                            currentOnValueChange(next)
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val next = fractionFromX(change.position.x)
                            dragFraction = next
                            currentOnValueChange(next)
                        },
                        onDragEnd = { dragFraction = null },
                        onDragCancel = { dragFraction = null }
                    )
                }
        ) {
            val trackDeep = QuicksilverColors.CobaltDeep
            val trackBorder = QuicksilverColors.DividerCobalt
            val fillMid = QuicksilverColors.CobaltMid
            val fillGlow = QuicksilverColors.CobaltGlow
            val fillSpec = QuicksilverColors.CobaltSpecular
            val tickColor = QuicksilverColors.CobaltIce.copy(alpha = 0.20f)
            val chromeBright = QuicksilverColors.ChromeBright
            val chromeHighlight = QuicksilverColors.ChromeHighlight
            val chromeMid = QuicksilverColors.ChromeMid
            val chromeShadow = QuicksilverColors.ChromeShadow

            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackHeight = 8.dp.toPx()
                val trackTop = (size.height - trackHeight) / 2f
                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                val usableWidth = (size.width - thumbRadiusPx * 2f).coerceAtLeast(1f)
                val thumbCenterX = thumbRadiusPx + usableWidth * displayFraction
                val centerY = size.height / 2f

                // Recessed groove
                drawRoundRect(
                    color = trackDeep,
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width, trackHeight),
                    cornerRadius = corner
                )

                groovePath.reset()
                groovePath.addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = trackTop,
                        right = size.width,
                        bottom = trackTop + trackHeight,
                        cornerRadius = corner
                    )
                )

                clipPath(groovePath) {
                    // Subtle hardware ticks at 25%, 50%, 75%
                    for (step in 1..3) {
                        val tickX = thumbRadiusPx + usableWidth * (step * 0.25f)
                        drawLine(
                            color = tickColor,
                            start = Offset(tickX, trackTop + 1.dp.toPx()),
                            end = Offset(tickX, trackTop + trackHeight - 1.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                    }

                    // Active fill clipped cleanly to the groove
                    if (thumbCenterX > 0f) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(fillMid, fillGlow, fillSpec),
                                startX = 0f,
                                endX = thumbCenterX.coerceAtLeast(1f)
                            ),
                            topLeft = Offset(0f, trackTop),
                            size = Size(thumbCenterX, trackHeight)
                        )
                        // Top glossy specular highlight
                        drawRect(
                            color = Color.White.copy(alpha = 0.26f),
                            topLeft = Offset(0f, trackTop),
                            size = Size(thumbCenterX, trackHeight * 0.34f)
                        )
                    }
                }

                // Groove rim
                drawRoundRect(
                    color = trackBorder,
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width, trackHeight),
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Glossy brushed-chrome thumb shadow
                drawCircle(
                    color = Color.Black.copy(alpha = 0.42f),
                    radius = thumbRadiusPx + 1.dp.toPx(),
                    center = Offset(thumbCenterX, centerY + 1.dp.toPx())
                )

                // Glossy brushed-chrome thumb body
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(chromeBright, chromeHighlight, chromeMid, chromeShadow),
                        startY = centerY - thumbRadiusPx,
                        endY = centerY + thumbRadiusPx
                    ),
                    radius = thumbRadiusPx,
                    center = Offset(thumbCenterX, centerY)
                )

                // Crisp chrome rim
                drawCircle(
                    color = chromeHighlight,
                    radius = thumbRadiusPx,
                    center = Offset(thumbCenterX, centerY),
                    style = Stroke(width = 1.dp.toPx())
                )

                // Center indicator dot
                drawCircle(
                    color = if (displayFraction > 0.01f) fillSpec else chromeShadow,
                    radius = 3.dp.toPx(),
                    center = Offset(thumbCenterX, centerY)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = badgeTextForFraction(displayFraction),
            style = MaterialTheme.typography.labelSmall,
            color = if (highlightBadge) QuicksilverColors.AccentFocus else QuicksilverColors.TextSecondary,
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp)
        )
    }
}

@Composable
private fun QuickFooterButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(QuicksilverColors.CobaltDeep.copy(alpha = 0.90f), shape)
            .border(1.dp, QuicksilverColors.ChromeMid.copy(alpha = 0.7f), shape)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        SettingsGlyphIcon(size = 13.dp, tint = QuicksilverColors.CobaltIce)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = QuicksilverColors.ChromeBright
        )
    }
}
