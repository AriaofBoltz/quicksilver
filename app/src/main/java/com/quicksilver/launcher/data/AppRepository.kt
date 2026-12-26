package com.quicksilver.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import com.quicksilver.launcher.model.AppInfo
import com.quicksilver.launcher.ui.components.AppGlyphCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Loads and caches all launchable applications using Android's LauncherApps API,
 * staying live-synced with package installations, removals, and updates.
 */
class AppRepository(private val context: Context) {

    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refresh()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refresh()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = refresh()
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refresh()
    }

    init {
        launcherApps.registerCallback(callback)
        refresh()
    }

    fun refresh() {
        scope.launch {
            val loaded = loadAppsInternal()
            _apps.value = loaded
        }
    }

    private suspend fun loadAppsInternal(): List<AppInfo> = withContext(Dispatchers.IO) {
        val selfPackage = context.packageName
        val profiles = userManager.userProfiles
        val result = ArrayList<AppInfo>(96)

        for (profile in profiles) {
            val activities: List<LauncherActivityInfo> = try {
                launcherApps.getActivityList(null, profile)
            } catch (_: Throwable) {
                emptyList()
            }
            for (info in activities) {
                val pkg = info.applicationInfo.packageName
                if (pkg == selfPackage) continue

                val icon = try {
                    info.getBadgedIcon(context.resources.displayMetrics.densityDpi)
                } catch (_: Throwable) {
                    null
                }
                result.add(
                    AppInfo(
                        packageName = pkg,
                        activityName = info.componentName.className,
                        label = info.label?.toString()?.trim().orEmpty().ifEmpty { pkg },
                        userHandle = profile,
                        icon = icon
                    )
                )
            }
        }

        result.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        AppGlyphCache.prewarm(result.map { it.icon })
        result
    }

    fun launchApp(app: AppInfo): Boolean {
        return try {
            launcherApps.startMainActivity(app.componentName, app.userHandle, null, null)
            true
        } catch (_: Throwable) {
            try {
                val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)?.apply {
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
    }

    fun launchPackage(packageName: String): Boolean {
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)?.apply {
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

    fun openAppInfo(app: AppInfo) {
        try {
            launcherApps.startAppDetailsActivity(app.componentName, app.userHandle, null, null)
        } catch (_: Throwable) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun uninstallApp(app: AppInfo) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun cleanup() {
        try {
            launcherApps.unregisterCallback(callback)
        } catch (_: Throwable) {
        }
    }
}
