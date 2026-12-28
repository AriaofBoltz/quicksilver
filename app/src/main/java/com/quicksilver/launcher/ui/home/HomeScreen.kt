package com.quicksilver.launcher.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.model.NotificationItem
import com.quicksilver.launcher.ui.drawer.PlaylistAppDrawer
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import com.quicksilver.launcher.ui.viewmodel.LauncherUiState

/**
 * Primary Quicksilver Home Screen:
 * - Adaptive Neo-Y2K backdrop (System Wallpaper + dark mode scrim)
 * - Top Status & Inline Media HUD
 * - Central Radial Chrome Hub
 * - Fluid swipe-up gesture to reveal the Playlist App Drawer
 */
@Composable
fun HomeScreen(
    uiState: LauncherUiState,
    onLaunchApp: (AppInfo) -> Unit,
    onHideApp: (AppInfo) -> Unit,
    onOpenAppInfo: (AppInfo) -> Unit,
    onUninstallApp: (AppInfo) -> Unit,
    onEditSlot: (Int) -> Unit,
    onOpenDrawer: (Boolean) -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenQuickAccess: () -> Unit,
    onCloseQuickAccess: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onToggleBluetooth: () -> Unit,
    onCycleRingerMode: () -> Unit,
    onSetMediaVolume: (Float) -> Unit,
    onSetBrightness: (Float) -> Unit,
    onOpenInternetPanel: () -> Unit,
    onOpenMobileDataPanel: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenNotification: (NotificationItem) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onGrantNotificationPermission: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onPlayPause: () -> Unit,
    onSkipPrev: () -> Unit,
    onSkipNext: () -> Unit,
    onOpenMediaApp: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backdropModifier = if (uiState.isDarkModeActive) {
        Modifier.background(QuicksilverColors.WallpaperScrim)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(backdropModifier)
            .pointerInput(uiState.isDrawerOpen, uiState.isQuickAccessOpen) {
                if (!uiState.isDrawerOpen && !uiState.isQuickAccessOpen) {
                    var totalDragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDragY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            totalDragY += dragAmount
                            if (totalDragY < -65f) {
                                totalDragY = 0f
                                onOpenDrawer(false)
                            } else if (totalDragY > 55f) {
                                totalDragY = 0f
                                onOpenQuickAccess()
                            }
                        }
                    )
                }
            }
    ) {
        // Main sparse Home layout
        val systemTopInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        val cutoutTopPadding = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
        val topPadding = if (uiState.settings.customStatusBarEnabled) 4.dp else 10.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer()
                .then(
                    if (uiState.settings.customStatusBarEnabled) {
                        Modifier.windowInsetsPadding(
                            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                        )
                    } else {
                        Modifier.windowInsetsPadding(systemTopInsets.only(WindowInsetsSides.Top))
                    }
                )
                .navigationBarsPadding()
                .padding(start = 18.dp, end = 18.dp, top = topPadding, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(uiState.isQuickAccessOpen) {
                        if (!uiState.isQuickAccessOpen) {
                            var dragY = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dragY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragY += dragAmount
                                    if (dragY > 45f) {
                                        dragY = 0f
                                        onOpenQuickAccess()
                                    }
                                }
                            )
                        }
                    }
            ) {
                if (uiState.settings.customStatusBarEnabled) {
                    // Custom Neo-Y2K Status Bar flush at top edge (left/right of center camera cutout)
                    QuicksilverStatusBar(
                        systemStatus = uiState.systemStatus,
                        notificationCount = if (uiState.settings.customNotificationsEnabled) {
                            uiState.notifications.size
                        } else {
                            0
                        },
                        onOpenQuickAccess = onOpenQuickAccess,
                        minHeight = cutoutTopPadding.coerceAtLeast(28.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
                // Top Status + Inline Media HUD
                StatusMediaHud(
                    mediaState = uiState.mediaState,
                    onPlayPause = onPlayPause,
                    onSkipPrev = onSkipPrev,
                    onSkipNext = onSkipNext,
                    onOpenMediaApp = onOpenMediaApp,
                    onOpenSettings = onOpenSettings,
                    isVisible = !uiState.isDrawerOpen && !uiState.isQuickAccessOpen
                )
            }

            // Centerpiece Radial Chrome Hub
            RadialChromeHub(
                radialApps = uiState.radialApps,
                iconColorMode = uiState.settings.iconColorMode,
                wheelSmearEnabled = uiState.settings.wheelSmearEnabled,
                onLaunchApp = onLaunchApp,
                onEditSlot = onEditSlot,
                onCenterCoreTap = { onOpenDrawer(true) }
            )

            // Minimal bottom swipe-up handle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenDrawer(false) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(3.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    QuicksilverColors.ChromeBright,
                                    Color.Transparent
                                )
                            )
                        )
                )
                Text(
                    text = "ALL APPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = QuicksilverColors.CobaltIce.copy(alpha = 0.72f),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        // Custom Neo-Y2K Quick Access Shade Overlay (swipe down or tap status bar)
        AnimatedVisibility(
            visible = uiState.isQuickAccessOpen,
            enter = slideInVertically(
                initialOffsetY = { -it },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + fadeOut()
        ) {
            QuickAccessShade(
                systemStatus = uiState.systemStatus,
                notifications = uiState.notifications,
                hasNotificationPermission = uiState.hasNotificationPermission,
                iconColorMode = uiState.settings.iconColorMode,
                showQuickAccess = uiState.settings.customQuickAccessEnabled,
                showNotifications = uiState.settings.customNotificationsEnabled,
                respectSystemStatusBar = !uiState.settings.customStatusBarEnabled,
                onToggleFlashlight = onToggleFlashlight,
                onToggleBluetooth = onToggleBluetooth,
                onCycleRingerMode = onCycleRingerMode,
                onSetMediaVolume = onSetMediaVolume,
                onSetBrightness = onSetBrightness,
                onOpenInternetPanel = onOpenInternetPanel,
                onOpenMobileDataPanel = onOpenMobileDataPanel,
                onOpenBluetoothSettings = onOpenBluetoothSettings,
                onOpenSystemSettings = onOpenSystemSettings,
                onOpenLauncherSettings = onOpenSettings,
                onOpenNotification = onOpenNotification,
                onDismissNotification = onDismissNotification,
                onClearAllNotifications = onClearAllNotifications,
                onGrantNotificationPermission = onGrantNotificationPermission,
                onClose = onCloseQuickAccess
            )
        }

        // Playlist-Style App Drawer Overlay
        AnimatedVisibility(
            visible = uiState.isDrawerOpen,
            enter = slideInVertically(
                initialOffsetY = { it / 8 },
                animationSpec = tween(durationMillis = 90)
            ) + fadeIn(animationSpec = tween(durationMillis = 75)),
            exit = slideOutVertically(
                targetOffsetY = { it / 6 },
                animationSpec = tween(durationMillis = 90)
            ) + fadeOut(animationSpec = tween(durationMillis = 75))
        ) {
            PlaylistAppDrawer(
                drawerAppsState = uiState.drawerAppsState,
                searchQuery = uiState.searchQuery,
                focusSearchOnOpen = uiState.focusSearchOnOpen,
                showDrawerIcons = uiState.settings.showDrawerIcons,
                iconColorMode = uiState.settings.iconColorMode,
                onSearchQueryChange = onSearchQueryChange,
                onLaunchApp = onLaunchApp,
                onHideApp = onHideApp,
                onOpenAppInfo = onOpenAppInfo,
                onUninstallApp = onUninstallApp,
                onClose = onCloseDrawer
            )
        }
    }
}
