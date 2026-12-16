package com.quicksilver.launcher.service

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.quicksilver.launcher.QuicksilverApplication

/**
 * NotificationListenerService powering both Quicksilver's Inline Media HUD
 * (via MediaSessionManager) and the custom Neo-Y2K Notification Center.
 */
class QuicksilverNotificationListener : NotificationListenerService() {

    private val notificationRepository
        get() = (application as? QuicksilverApplication)?.notificationRepository

    override fun onListenerConnected() {
        super.onListenerConnected()
        notificationRepository?.attachService(this)
    }

    override fun onListenerDisconnected() {
        notificationRepository?.detachService(this)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        notificationRepository?.syncFromConnectedService()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        notificationRepository?.syncFromConnectedService()
    }
}
