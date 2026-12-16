package com.quicksilver.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.data.NotificationRepository
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.model.NotificationItem
import com.quicksilver.launcher.ui.components.AppGlyph
import com.quicksilver.launcher.ui.components.ChamferedCobaltPanel
import com.quicksilver.launcher.ui.components.CloseGlyphIcon
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import java.util.Locale

/**
 * Quicksilver's Neo-Y2K Notification Center panel, rendered inside the drop-down shade
 * directly below the Quick Access spheres & scrubbers.
 */
@Composable
fun NotificationCenterPanel(
    notifications: List<NotificationItem>,
    hasPermission: Boolean,
    iconColorMode: IconColorMode,
    onOpenNotification: (NotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hasClearable = notifications.any { it.isClearable }

    ChamferedCobaltPanel(
        modifier = modifier.fillMaxWidth(),
        topStartChamfer = 14.dp,
        topEndChamfer = 14.dp,
        bottomEndChamfer = 16.dp,
        bottomStartChamfer = 16.dp,
        bezelWidth = 2.dp,
        panelAlpha = 0.94f
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Brushed-Chrome Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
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
                    text = "NOTIFICATIONS // ${notifications.size.toString().padStart(2, '0')}",
                    style = MaterialTheme.typography.titleSmall,
                    color = QuicksilverColors.TextOnChrome
                )

                if (hasPermission && hasClearable) {
                    Text(
                        text = "CLEAR",
                        style = MaterialTheme.typography.titleSmall,
                        color = QuicksilverColors.TextOnChrome,
                        modifier = Modifier
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClearAll()
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }

            when {
                !hasPermission -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "NOTIFICATION ACCESS",
                                style = MaterialTheme.typography.labelSmall,
                                color = QuicksilverColors.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Enable listener access to display and manage alerts here",
                                style = MaterialTheme.typography.bodyMedium,
                                color = QuicksilverColors.TextMuted
                            )
                        }
                        val btnShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .clip(btnShape)
                                .background(QuicksilverColors.CobaltDeep, btnShape)
                                .border(1.dp, QuicksilverColors.AccentFocus, btnShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onGrantPermission()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "ENABLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = QuicksilverColors.AccentFocus
                            )
                        }
                    }
                }

                notifications.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ALL CLEAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = QuicksilverColors.TextMuted
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(
                            items = notifications,
                            key = { it.key }
                        ) { item ->
                            SwipeableNotificationCard(
                                item = item,
                                iconColorMode = iconColorMode,
                                onOpen = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenNotification(item)
                                },
                                onDismiss = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDismissNotification(item.key)
                                },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeableNotificationCard(
    item: NotificationItem,
    iconColorMode: IconColorMode,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState()

    LaunchedEffect(dismissState.currentValue) {
        if (item.isClearable && dismissState.currentValue != SwipeToDismissBoxValue.Settled) {
            onDismiss()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.fillMaxWidth(),
        enableDismissFromStartToEnd = item.isClearable,
        enableDismissFromEndToStart = item.isClearable,
        backgroundContent = {
            val cardShape = RoundedCornerShape(12.dp)
            val align = when (dismissState.dismissDirection) {
                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.CenterEnd
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(cardShape)
                    .background(QuicksilverColors.CobaltGlow.copy(alpha = 0.25f), cardShape)
                    .padding(horizontal = 16.dp),
                contentAlignment = align
            ) {
                if (item.isClearable) {
                    CloseGlyphIcon(size = 12.dp, tint = QuicksilverColors.CobaltIce)
                }
            }
        }
    ) {
        NotificationCardRow(
            item = item,
            iconColorMode = iconColorMode,
            onOpen = onOpen,
            onDismiss = onDismiss
        )
    }
}

@Composable
private fun NotificationCardRow(
    item: NotificationItem,
    iconColorMode: IconColorMode,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val cardShape = RoundedCornerShape(12.dp)
    val timeTag = NotificationRepository.formatRelativeTime(item.postTimeMillis)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(QuicksilverColors.CobaltDeep.copy(alpha = 0.92f), cardShape)
            .border(1.dp, QuicksilverColors.DividerCobalt, cardShape)
            .clickable(onClick = onOpen)
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // App Icon in subtle chrome-rimmed socket
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(QuicksilverColors.CobaltPanel.copy(alpha = 0.72f), CircleShape)
                .border(1.dp, QuicksilverColors.ChromeMid.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AppGlyph(
                drawable = item.appIcon,
                label = item.appName,
                iconColorMode = iconColorMode,
                size = 20.dp
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = item.appName.uppercase(Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = QuicksilverColors.CobaltIce,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = timeTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = QuicksilverColors.TextMuted
                    )
                }

                if (item.isClearable) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        CloseGlyphIcon(size = 9.dp, tint = QuicksilverColors.TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = QuicksilverColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (item.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = QuicksilverColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
