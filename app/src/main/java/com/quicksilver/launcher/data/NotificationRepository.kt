package com.quicksilver.launcher.data

import android.app.ActivityOptions
import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.quicksilver.launcher.model.NotificationItem
import com.quicksilver.launcher.service.QuicksilverNotificationListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference
import java.util.concurrent.ConcurrentHashMap

/**
 * Reactive store for active Android notifications fed by QuicksilverNotificationListener.
 * Handles deduplication, media-session filtering, app-name caching, open, and dismiss actions.
 */
class NotificationRepository(private val context: Context) {

    private val listenerComponent =
        ComponentName(context, QuicksilverNotificationListener::class.java)
    private val appNameCache = ConcurrentHashMap<String, String>()
    private val appIconCache = ConcurrentHashMap<String, Drawable>()

    @Volatile
    private var serviceRef: WeakReference<NotificationListenerService>? = null

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _hasPermission = MutableStateFlow(false)
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    fun refreshPermission() {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: ""
        val permitted = enabled.contains(listenerComponent.flattenToString()) ||
            enabled.contains(context.packageName)
        _hasPermission.value = permitted
        if (!permitted) {
            _notifications.value = emptyList()
        } else {
            syncFromConnectedService()
        }
    }

    fun attachService(service: NotificationListenerService) {
        serviceRef = WeakReference(service)
        _hasPermission.value = true
        syncFromConnectedService()
    }

    fun detachService(service: NotificationListenerService) {
        if (serviceRef?.get() === service) {
            serviceRef = null
        }
    }

    fun syncFromConnectedService() {
        val service = serviceRef?.get() ?: return
        val active = try {
            service.activeNotifications
        } catch (_: Throwable) {
            null
        } ?: return
        updateFromStatusBarNotifications(active)
    }

    private fun updateFromStatusBarNotifications(sbns: Array<StatusBarNotification>) {
        val selfPkg = context.packageName

        // Identify packages that have non-summary child notifications so we can skip duplicate group summaries
        val packagesWithChildren = HashSet<String>()
        for (sbn in sbns) {
            val isSummary = (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            if (!isSummary && sbn.packageName != selfPkg) {
                packagesWithChildren.add(sbn.packageName)
            }
        }

        val result = ArrayList<NotificationItem>(sbns.size)
        for (sbn in sbns) {
            if (sbn.packageName == selfPkg) continue

            val notif = sbn.notification ?: continue
            val extras = notif.extras

            // Skip media session notifications (already displayed in Inline Media HUD)
            if (extras != null && extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) {
                continue
            }

            // Skip duplicate group summaries when individual child notifications exist
            val isSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0
            if (isSummary && sbn.packageName in packagesWithChildren) {
                continue
            }

            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = (
                extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)
                )?.toString()?.trim().orEmpty()

            // Skip completely empty silent/background system notifications
            if (title.isEmpty() && text.isEmpty()) continue

            result.add(
                NotificationItem(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = resolveAppName(sbn.packageName),
                    appIcon = resolveAppIcon(sbn.packageName),
                    title = title.ifEmpty { resolveAppName(sbn.packageName) },
                    text = text,
                    postTimeMillis = sbn.postTime,
                    isClearable = sbn.isClearable,
                    contentIntent = notif.contentIntent
                )
            )
        }

        result.sortByDescending { it.postTimeMillis }
        _notifications.value = result
    }

    private fun resolveAppName(packageName: String): String {
        return appNameCache.getOrPut(packageName) {
            try {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(packageName, 0)
                pm.getApplicationLabel(appInfo).toString().trim().ifEmpty { packageName }
            } catch (_: Throwable) {
                packageName.substringAfterLast('.')
            }
        }
    }

    private fun resolveAppIcon(packageName: String): Drawable? {
        appIconCache[packageName]?.let { return it }
        return try {
            val icon = context.packageManager.getApplicationIcon(packageName)
            appIconCache.putIfAbsent(packageName, icon)
            icon
        } catch (_: Throwable) {
            null
        }
    }

    fun dismiss(key: String) {
        val service = serviceRef?.get()
        if (service != null) {
            try {
                service.cancelNotification(key)
            } catch (_: Throwable) {
            }
        }
        _notifications.value = _notifications.value.filterNot { it.key == key }
    }

    fun clearAll() {
        val service = serviceRef?.get()
        val clearable = _notifications.value.filter { it.isClearable }
        if (service != null) {
            for (item in clearable) {
                try {
                    service.cancelNotification(item.key)
                } catch (_: Throwable) {
                }
            }
        }
        _notifications.value = _notifications.value.filterNot { it.isClearable }
    }

    fun openNotification(item: NotificationItem): Boolean {
        val pi = item.contentIntent
        if (pi != null) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    pi.send(context, 0, null, null, null, null, opts.toBundle())
                } else {
                    pi.send()
                }
                return true
            } catch (_: Throwable) {
            }
        }
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(item.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun openListenerSettings() {
        try {
            context.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        } catch (_: Throwable) {
        }
    }

    companion object {
        fun formatRelativeTime(postTimeMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
            val diffSec = ((nowMillis - postTimeMillis) / 1000L).coerceAtLeast(0L)
            return when {
                diffSec < 60L -> "NOW"
                diffSec < 3600L -> "${diffSec / 60L}M"
                diffSec < 86_400L -> "${diffSec / 3600L}H"
                else -> "${diffSec / 86_400L}D"
            }
        }
    }
}
