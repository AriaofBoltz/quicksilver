package com.quicksilver.launcher

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quicksilver.launcher.ui.components.AppGlyphCache
import com.quicksilver.launcher.ui.components.FpsOverlay
import com.quicksilver.launcher.ui.home.HomeScreen
import com.quicksilver.launcher.ui.settings.SettingsOverlay
import com.quicksilver.launcher.ui.settings.SlotPickerSheet
import com.quicksilver.launcher.ui.theme.QuicksilverColors
import com.quicksilver.launcher.ui.theme.QuicksilverTheme
import com.quicksilver.launcher.ui.viewmodel.LauncherViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        window.attributes = window.attributes.apply {
            layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else {
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            val hideStatus = viewModel.uiState.value.settings.customStatusBarEnabled
            if (hideStatus && insets.isVisible(WindowInsetsCompat.Type.statusBars())) {
                syncSystemStatusBar(hide = true)
            }
            ViewCompat.onApplyWindowInsets(view, insets)
        }
        hideSystemStatusBar()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            var askedPhonePerm by remember { mutableStateOf(false) }
            val phonePermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    viewModel.onResume()
                }
            }

            LaunchedEffect(uiState.settings.customStatusBarEnabled) {
                syncSystemStatusBar(uiState.settings.customStatusBarEnabled)
                if (uiState.settings.customStatusBarEnabled && !askedPhonePerm) {
                    val granted = ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.READ_PHONE_STATE
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        askedPhonePerm = true
                        phonePermLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                    }
                }
            }

            QuicksilverTheme(
                themePreset = uiState.settings.themePreset,
                customColorHue = uiState.settings.customColorHue,
                customColorSaturation = uiState.settings.customColorSaturation,
                customColorValue = uiState.settings.customColorValue,
                framePreset = uiState.settings.framePreset,
                customFrameHue = uiState.settings.customFrameHue,
                customFrameSaturation = uiState.settings.customFrameSaturation,
                customFrameValue = uiState.settings.customFrameValue,
                darkMode = uiState.isDarkModeActive
            ) {
                val iconAccent = QuicksilverColors.CobaltSpecular
                val iconBase = QuicksilverColors.CobaltDeep
                LaunchedEffect(
                    uiState.allApps,
                    uiState.settings.showDrawerIcons,
                    uiState.settings.iconColorMode,
                    iconAccent,
                    iconBase
                ) {
                    if (uiState.allApps.isNotEmpty() && uiState.settings.showDrawerIcons) {
                        withContext(Dispatchers.Default) {
                            AppGlyphCache.prewarmTinted(
                                apps = uiState.allApps,
                                mode = uiState.settings.iconColorMode,
                                themeAccent = iconAccent,
                                themeBase = iconBase
                            )
                        }
                    }
                }

                // Intercept back navigation so launcher never exits to a blank stack
                BackHandler(enabled = true) {
                    when {
                        uiState.editingSlotIndex != null -> viewModel.closeSlotPicker()
                        uiState.isSettingsOpen -> viewModel.closeSettings()
                        uiState.isQuickAccessOpen -> viewModel.closeQuickAccess()
                        uiState.isDrawerOpen -> viewModel.closeDrawer()
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(
                        uiState = uiState,
                        onLaunchApp = viewModel::launchApp,
                        onHideApp = viewModel::hideApp,
                        onOpenAppInfo = viewModel::openAppInfo,
                        onUninstallApp = viewModel::uninstallApp,
                        onEditSlot = viewModel::openSlotPicker,
                        onOpenDrawer = viewModel::openDrawer,
                        onCloseDrawer = viewModel::closeDrawer,
                        onOpenQuickAccess = viewModel::openQuickAccess,
                        onCloseQuickAccess = viewModel::closeQuickAccess,
                        onToggleFlashlight = viewModel::toggleFlashlight,
                        onToggleBluetooth = viewModel::toggleBluetooth,
                        onCycleRingerMode = viewModel::cycleRingerMode,
                        onSetMediaVolume = viewModel::setMediaVolume,
                        onSetBrightness = viewModel::setBrightness,
                        onOpenInternetPanel = viewModel::openInternetPanel,
                        onOpenMobileDataPanel = viewModel::openMobileDataPanel,
                        onOpenBluetoothSettings = viewModel::openBluetoothSettings,
                        onOpenSystemSettings = viewModel::openSystemSettings,
                        onOpenNotification = viewModel::openNotification,
                        onDismissNotification = viewModel::dismissNotification,
                        onClearAllNotifications = viewModel::clearAllNotifications,
                        onGrantNotificationPermission = viewModel::openNotificationAccessSettings,
                        onSearchQueryChange = viewModel::onSearchQueryChanged,
                        onPlayPause = viewModel::toggleMediaPlayPause,
                        onSkipPrev = viewModel::skipMediaPrev,
                        onSkipNext = viewModel::skipMediaNext,
                        onOpenMediaApp = viewModel::openActiveMediaApp,
                        onOpenSettings = viewModel::openSettings
                    )

                    AnimatedVisibility(
                        visible = uiState.editingSlotIndex != null,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        val slotIndex = uiState.editingSlotIndex ?: 0
                        SlotPickerSheet(
                            slotIndex = slotIndex,
                            allApps = uiState.allApps,
                            iconColorMode = uiState.settings.iconColorMode,
                            onSelectApp = { app -> viewModel.assignSlot(slotIndex, app) },
                            onClearSlot = { viewModel.assignSlot(slotIndex, null) },
                            onDismiss = viewModel::closeSlotPicker
                        )
                    }

                    AnimatedVisibility(
                        visible = uiState.isSettingsOpen,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        SettingsOverlay(
                            settings = uiState.settings,
                            hiddenApps = uiState.hiddenApps,
                            isDarkModeActive = uiState.isDarkModeActive,
                            mediaState = uiState.mediaState,
                            onThemePresetChange = viewModel::setThemePreset,
                            onCustomColorChange = viewModel::setCustomColor,
                            onSaveCustomColor = viewModel::saveCustomColor,
                            onDeleteSavedCustomColor = viewModel::deleteSavedCustomColor,
                            onFramePresetChange = viewModel::setFramePreset,
                            onCustomFrameColorChange = viewModel::setCustomFrameColor,
                            onDarkModeChange = viewModel::setDarkModeEnabled,
                            onAutoDarkModeScheduleChange = viewModel::setAutoDarkModeSchedule,
                            onCustomStatusBarChange = viewModel::setCustomStatusBarEnabled,
                            onCustomQuickAccessChange = viewModel::setCustomQuickAccessEnabled,
                            onCustomNotificationsChange = viewModel::setCustomNotificationsEnabled,
                            onIconColorModeChange = viewModel::setIconColorMode,
                            onShowDrawerIconsChange = viewModel::setShowDrawerIcons,
                            onFuzzySearchChange = viewModel::setFuzzySearchEnabled,
                            onOpenSearchOnDrawerChange = viewModel::setOpenSearchOnDrawer,
                            onAutoLaunchChange = viewModel::setAutoLaunchSingleMatch,
                            onRadialSlotCountChange = viewModel::setRadialSlotCount,
                            onWheelSmearChange = viewModel::setWheelSmearEnabled,
                            onShowFpsOverlayChange = viewModel::setShowFpsOverlay,
                            onRestoreApp = viewModel::restoreApp,
                            onRestoreAllHiddenApps = viewModel::restoreAllHiddenApps,
                            onDismiss = viewModel::closeSettings
                        )
                    }

                    if (uiState.settings.showFpsOverlay) {
                        FpsOverlay(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(top = 28.dp, end = 12.dp)
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        syncSystemStatusBar(viewModel.uiState.value.settings.customStatusBarEnabled)
        viewModel.onResume()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            syncSystemStatusBar(viewModel.uiState.value.settings.customStatusBarEnabled)
        }
    }

    private fun hideSystemStatusBar() = syncSystemStatusBar(hide = true)

    private fun syncSystemStatusBar(hide: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (hide) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
            controller.show(WindowInsetsCompat.Type.statusBars())
        }
    }

    override fun onPause() {
        viewModel.onPause()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Pressing Home returns cleanly to the Radial Chrome Hub
        if (Intent.ACTION_MAIN == intent.action) {
            viewModel.resetToHome()
        }
    }
}
