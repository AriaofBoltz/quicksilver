package com.quicksilver.launcher.ui.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.quicksilver.launcher.QuicksilverApplication
import com.quicksilver.launcher.data.FuzzyMatcher
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.model.DarkModeSchedule
import com.quicksilver.launcher.model.FramePreset
import com.quicksilver.launcher.model.IconColorMode
import com.quicksilver.launcher.model.LauncherSettings
import com.quicksilver.launcher.model.MediaState
import com.quicksilver.launcher.model.NotificationItem
import com.quicksilver.launcher.model.SystemStatusState
import com.quicksilver.launcher.model.ThemePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class DrawerAppsState(
    val apps: List<AppInfo> = emptyList(),
    val availableLetters: Set<Char> = emptySet(),
    val letterIndexMap: Map<Char, Int> = emptyMap()
)

internal fun buildDrawerAppsState(apps: List<AppInfo>): DrawerAppsState {
    if (apps.isEmpty()) return DrawerAppsState()
    val letters = HashSet<Char>(27)
    val indexMap = HashMap<Char, Int>(27)
    apps.forEachIndexed { idx, app ->
        val letter = app.indexLetter
        letters.add(letter)
        if (!indexMap.containsKey(letter)) {
            indexMap[letter] = idx
        }
    }
    return DrawerAppsState(
        apps = apps,
        availableLetters = letters,
        letterIndexMap = indexMap
    )
}

data class LauncherUiState(
    val allApps: List<AppInfo> = emptyList(),
    val filteredApps: List<AppInfo> = emptyList(),
    val drawerAppsState: DrawerAppsState = DrawerAppsState(),
    val hiddenApps: List<AppInfo> = emptyList(),
    val radialApps: List<AppInfo?> = List(6) { null },
    val settings: LauncherSettings = LauncherSettings(),
    val isDarkModeActive: Boolean = false,
    val mediaState: MediaState = MediaState(),
    val systemStatus: SystemStatusState = SystemStatusState(),
    val notifications: List<NotificationItem> = emptyList(),
    val hasNotificationPermission: Boolean = false,
    val isDrawerOpen: Boolean = false,
    val isQuickAccessOpen: Boolean = false,
    val focusSearchOnOpen: Boolean = false,
    val searchQuery: String = "",
    val editingSlotIndex: Int? = null,
    val isSettingsOpen: Boolean = false
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as QuicksilverApplication
    private val appRepository = app.appRepository
    private val settingsRepository = app.settingsRepository
    private val mediaBridge = app.mediaControllerBridge
    private val systemBridge = app.systemControlsBridge
    private val notificationRepository = app.notificationRepository

    private val isDrawerOpen = MutableStateFlow(false)
    private val isQuickAccessOpen = MutableStateFlow(false)
    private val focusSearchOnOpen = MutableStateFlow(false)
    private val searchQuery = MutableStateFlow("")
    private val editingSlotIndex = MutableStateFlow<Int?>(null)
    private val isSettingsOpen = MutableStateFlow(false)
    private val isAutoDarkWindowActive = MutableStateFlow(DarkModeSchedule.isCurrentlyScheduled())

    init {
        viewModelScope.launch {
            while (true) {
                isAutoDarkWindowActive.value = DarkModeSchedule.isCurrentlyScheduled()
                delay(30_000L)
            }
        }
    }

    private val settingsFlow = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LauncherSettings()
    )

    private val drawerFlagsFlow = combine(
        isDrawerOpen,
        isQuickAccessOpen,
        focusSearchOnOpen,
        searchQuery
    ) { drawer, quickAccess, focusSearch, query ->
        DrawerFlags(drawer, quickAccess, focusSearch, query)
    }

    private val uiFlagsFlow = combine(
        drawerFlagsFlow,
        editingSlotIndex,
        isSettingsOpen,
        isAutoDarkWindowActive
    ) { drawerFlags, editSlot, settingsOpen, autoDark ->
        UiFlags(
            isDrawerOpen = drawerFlags.isDrawerOpen,
            isQuickAccessOpen = drawerFlags.isQuickAccessOpen,
            focusSearchOnOpen = drawerFlags.focusSearchOnOpen,
            searchQuery = drawerFlags.searchQuery,
            editingSlotIndex = editSlot,
            isSettingsOpen = settingsOpen,
            isAutoDarkWindowActive = autoDark
        )
    }

    private val notificationBundleFlow = combine(
        notificationRepository.notifications,
        notificationRepository.hasPermission
    ) { items, hasPerm ->
        Pair(items, hasPerm)
    }

    private val systemBundleFlow = combine(
        mediaBridge.mediaState,
        systemBridge.statusState,
        notificationBundleFlow
    ) { media, systemStatus, notifPair ->
        SystemBundle(media, systemStatus, notifPair.first, notifPair.second)
    }

    private val appListConfigFlow = settingsFlow
        .map { AppListConfig(it.hiddenAppKeys, it.radialSlots, it.radialSlotCount) }
        .distinctUntilChanged()

    private val derivedAppListsFlow = combine(
        appRepository.apps,
        appListConfigFlow
    ) { apps, cfg ->
        val appByKey = apps.associateBy { it.componentKey }
        val radialApps = (0 until cfg.radialSlotCount).map { idx ->
            cfg.radialSlots.getOrNull(idx)?.let { key -> appByKey[key] }
        }
        val visibleApps = if (cfg.hiddenAppKeys.isEmpty()) {
            apps
        } else {
            apps.filterNot { it.componentKey in cfg.hiddenAppKeys }
        }
        val hiddenApps = if (cfg.hiddenAppKeys.isEmpty()) {
            emptyList()
        } else {
            apps.filter { it.componentKey in cfg.hiddenAppKeys }
        }
        DerivedAppLists(
            allApps = apps,
            visibleApps = visibleApps,
            hiddenApps = hiddenApps,
            radialApps = radialApps,
            fullDrawerState = buildDrawerAppsState(visibleApps)
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DerivedAppLists()
    )

    private val searchConfigFlow = combine(
        searchQuery,
        settingsFlow.map { it.fuzzySearchEnabled }.distinctUntilChanged()
    ) { query, fuzzy ->
        Pair(query, fuzzy)
    }.distinctUntilChanged()

    private val drawerAppsStateFlow = combine(
        derivedAppListsFlow,
        searchConfigFlow
    ) { lists, (query, fuzzy) ->
        if (query.isBlank()) {
            lists.fullDrawerState
        } else {
            val ranked = FuzzyMatcher.filterAndRank(
                items = lists.visibleApps,
                query = query,
                fuzzy = fuzzy
            ) { it.label }
            buildDrawerAppsState(ranked)
        }
    }.flowOn(Dispatchers.Default).distinctUntilChanged()

    private val appBundleFlow = combine(
        derivedAppListsFlow,
        drawerAppsStateFlow
    ) { lists, drawerState ->
        Pair(lists, drawerState)
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        appBundleFlow,
        settingsFlow,
        systemBundleFlow,
        uiFlagsFlow
    ) { (lists, drawerState), settings, sys, flags ->
        val darkActive = if (settings.autoDarkModeSchedule) {
            flags.isAutoDarkWindowActive
        } else {
            settings.darkModeEnabled
        }

        LauncherUiState(
            allApps = lists.allApps,
            filteredApps = drawerState.apps,
            drawerAppsState = drawerState,
            hiddenApps = lists.hiddenApps,
            radialApps = lists.radialApps,
            settings = settings,
            isDarkModeActive = darkActive,
            mediaState = sys.media,
            systemStatus = sys.systemStatus,
            notifications = sys.notifications,
            hasNotificationPermission = sys.hasNotificationPermission,
            isDrawerOpen = flags.isDrawerOpen,
            isQuickAccessOpen = flags.isQuickAccessOpen,
            focusSearchOnOpen = flags.focusSearchOnOpen,
            searchQuery = flags.searchQuery,
            editingSlotIndex = flags.editingSlotIndex,
            isSettingsOpen = flags.isSettingsOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState()
    )

    fun onResume() {
        isAutoDarkWindowActive.value = DarkModeSchedule.isCurrentlyScheduled()
        mediaBridge.start()
        systemBridge.start()
        notificationRepository.refreshPermission()
    }

    fun onPause() {
        mediaBridge.stop()
        systemBridge.stop()
    }

    fun openDrawer(focusSearch: Boolean = false) {
        isQuickAccessOpen.value = false
        searchQuery.value = ""
        focusSearchOnOpen.value = focusSearch || settingsFlow.value.openSearchOnDrawer
        isDrawerOpen.value = true
    }

    fun closeDrawer() {
        isDrawerOpen.value = false
        focusSearchOnOpen.value = false
        searchQuery.value = ""
    }

    fun openQuickAccess() {
        val settings = uiState.value.settings
        if (!settings.customQuickAccessEnabled && !settings.customNotificationsEnabled) return
        isDrawerOpen.value = false
        systemBridge.refreshSnapshot()
        isQuickAccessOpen.value = true
    }

    fun closeQuickAccess() {
        isQuickAccessOpen.value = false
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
        val state = uiState.value
        if (state.settings.autoLaunchSingleMatch && query.trim().length >= 2) {
            val visible = state.allApps.filterNot { it.componentKey in state.settings.hiddenAppKeys }
            val matches = FuzzyMatcher.filterAndRank(
                items = visible,
                query = query,
                fuzzy = state.settings.fuzzySearchEnabled
            ) { it.label }
            if (matches.size == 1) {
                launchApp(matches.first())
            }
        }
    }

    fun launchApp(appInfo: AppInfo) {
        appRepository.launchApp(appInfo)
        closeDrawer()
    }

    fun openAppInfo(appInfo: AppInfo) {
        appRepository.openAppInfo(appInfo)
    }

    fun uninstallApp(appInfo: AppInfo) {
        appRepository.uninstallApp(appInfo)
    }

    fun hideApp(appInfo: AppInfo) {
        viewModelScope.launch { settingsRepository.hideApp(appInfo.componentKey) }
    }

    fun restoreApp(componentKey: String) {
        viewModelScope.launch { settingsRepository.restoreApp(componentKey) }
    }

    fun restoreAllHiddenApps() {
        viewModelScope.launch { settingsRepository.restoreAllApps() }
    }

    fun openSlotPicker(slotIndex: Int) {
        editingSlotIndex.value = slotIndex
    }

    fun closeSlotPicker() {
        editingSlotIndex.value = null
    }

    fun assignSlot(slotIndex: Int, appInfo: AppInfo?) {
        viewModelScope.launch {
            settingsRepository.setRadialSlot(slotIndex, appInfo?.componentKey)
        }
        editingSlotIndex.value = null
    }

    fun openSettings() {
        isSettingsOpen.value = true
    }

    fun closeSettings() {
        isSettingsOpen.value = false
    }

    fun setThemePreset(preset: ThemePreset) {
        viewModelScope.launch { settingsRepository.setThemePreset(preset) }
    }

    fun setCustomColor(hue: Float, saturation: Float, value: Float) {
        viewModelScope.launch { settingsRepository.setCustomColor(hue, saturation, value) }
    }

    fun saveCustomColor(name: String, hue: Float, saturation: Float, value: Float) {
        viewModelScope.launch { settingsRepository.saveCustomColor(name, hue, saturation, value) }
    }

    fun deleteSavedCustomColor(id: String) {
        viewModelScope.launch { settingsRepository.deleteSavedCustomColor(id) }
    }

    fun setFramePreset(preset: FramePreset) {
        viewModelScope.launch { settingsRepository.setFramePreset(preset) }
    }

    fun setCustomFrameColor(hue: Float, saturation: Float, value: Float) {
        viewModelScope.launch { settingsRepository.setCustomFrameColor(hue, saturation, value) }
    }

    fun setDarkModeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDarkModeEnabled(enabled) }
    }

    fun setAutoDarkModeSchedule(enabled: Boolean) {
        isAutoDarkWindowActive.value = DarkModeSchedule.isCurrentlyScheduled()
        viewModelScope.launch { settingsRepository.setAutoDarkModeSchedule(enabled) }
    }

    fun setCustomStatusBarEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setCustomStatusBarEnabled(enabled) }
    }

    fun setCustomQuickAccessEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setCustomQuickAccessEnabled(enabled)
            if (!enabled && !uiState.value.settings.customNotificationsEnabled) {
                isQuickAccessOpen.value = false
            }
        }
    }

    fun setCustomNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setCustomNotificationsEnabled(enabled)
            if (!enabled && !uiState.value.settings.customQuickAccessEnabled) {
                isQuickAccessOpen.value = false
            }
        }
    }

    fun setIconColorMode(mode: IconColorMode) {
        viewModelScope.launch { settingsRepository.setIconColorMode(mode) }
    }

    fun setShowDrawerIcons(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowDrawerIcons(enabled) }
    }

    fun setFuzzySearchEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFuzzySearchEnabled(enabled) }
    }

    fun setOpenSearchOnDrawer(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setOpenSearchOnDrawer(enabled) }
    }

    fun setAutoLaunchSingleMatch(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoLaunchSingleMatch(enabled) }
    }

    fun setRadialSlotCount(count: Int) {
        viewModelScope.launch { settingsRepository.setRadialSlotCount(count) }
    }

    fun setWheelSmearEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setWheelSmearEnabled(enabled) }
    }

    fun setShowFpsOverlay(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setShowFpsOverlay(enabled) }
    }

    // Inline Media HUD Controls
    fun toggleMediaPlayPause() = mediaBridge.togglePlayPause()
    fun skipMediaNext() = mediaBridge.skipNext()
    fun skipMediaPrev() = mediaBridge.skipPrev()
    fun openActiveMediaApp() {
        uiState.value.mediaState.packageName?.let { appRepository.launchPackage(it) }
    }

    // Quick Access Controls
    fun toggleFlashlight() = systemBridge.toggleFlashlight()
    fun toggleBluetooth() = systemBridge.toggleBluetooth()
    fun cycleRingerMode() = systemBridge.cycleRingerMode()
    fun setMediaVolume(fraction: Float) = systemBridge.setMediaVolume(fraction)
    fun setBrightness(fraction: Float) = systemBridge.setBrightness(fraction)
    fun openInternetPanel() {
        closeQuickAccess()
        systemBridge.openInternetPanel()
    }
    fun openMobileDataPanel() {
        closeQuickAccess()
        systemBridge.openMobileDataPanel()
    }
    fun openBluetoothSettings() {
        closeQuickAccess()
        systemBridge.openBluetoothSettings()
    }
    fun openSystemSettings() {
        closeQuickAccess()
        systemBridge.openSystemSettings()
    }

    // Notification Center Controls
    fun openNotification(item: NotificationItem) {
        closeQuickAccess()
        notificationRepository.openNotification(item)
    }
    fun dismissNotification(key: String) = notificationRepository.dismiss(key)
    fun clearAllNotifications() = notificationRepository.clearAll()
    fun openNotificationAccessSettings() {
        closeQuickAccess()
        notificationRepository.openListenerSettings()
    }

    fun resetToHome() {
        isSettingsOpen.value = false
        editingSlotIndex.value = null
        isQuickAccessOpen.value = false
        closeDrawer()
    }

    private data class AppListConfig(
        val hiddenAppKeys: Set<String>,
        val radialSlots: List<String?>,
        val radialSlotCount: Int
    )

    private data class DerivedAppLists(
        val allApps: List<AppInfo> = emptyList(),
        val visibleApps: List<AppInfo> = emptyList(),
        val hiddenApps: List<AppInfo> = emptyList(),
        val radialApps: List<AppInfo?> = List(6) { null },
        val fullDrawerState: DrawerAppsState = DrawerAppsState()
    )

    private data class SystemBundle(
        val media: MediaState,
        val systemStatus: SystemStatusState,
        val notifications: List<NotificationItem>,
        val hasNotificationPermission: Boolean
    )

    private data class DrawerFlags(
        val isDrawerOpen: Boolean,
        val isQuickAccessOpen: Boolean,
        val focusSearchOnOpen: Boolean,
        val searchQuery: String
    )

    private data class UiFlags(
        val isDrawerOpen: Boolean,
        val isQuickAccessOpen: Boolean,
        val focusSearchOnOpen: Boolean,
        val searchQuery: String,
        val editingSlotIndex: Int?,
        val isSettingsOpen: Boolean,
        val isAutoDarkWindowActive: Boolean
    )
}
