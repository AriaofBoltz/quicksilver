package com.quicksilver.launcher.model

import android.app.PendingIntent
import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable

@Immutable
data class NotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val appIcon: Drawable? = null,
    val title: String,
    val text: String,
    val postTimeMillis: Long,
    val isClearable: Boolean,
    val contentIntent: PendingIntent?
)
