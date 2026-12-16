package com.quicksilver.launcher

import android.app.Application
import com.quicksilver.launcher.data.AppRepository
import com.quicksilver.launcher.data.MediaControllerBridge
import com.quicksilver.launcher.data.NotificationRepository
import com.quicksilver.launcher.data.SettingsRepository
import com.quicksilver.launcher.data.SystemControlsBridge

class QuicksilverApplication : Application() {

    lateinit var appRepository: AppRepository
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var mediaControllerBridge: MediaControllerBridge
        private set

    lateinit var systemControlsBridge: SystemControlsBridge
        private set

    lateinit var notificationRepository: NotificationRepository
        private set

    override fun onCreate() {
        super.onCreate()
        appRepository = AppRepository(this)
        settingsRepository = SettingsRepository(this)
        mediaControllerBridge = MediaControllerBridge(this)
        systemControlsBridge = SystemControlsBridge(this)
        notificationRepository = NotificationRepository(this)
    }
}
