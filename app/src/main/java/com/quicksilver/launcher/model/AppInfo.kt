package com.quicksilver.launcher.model

import android.content.ComponentName
import android.graphics.drawable.Drawable
import android.os.UserHandle
import androidx.compose.runtime.Immutable

@Immutable
data class AppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
    val userHandle: UserHandle,
    val icon: Drawable?
) {
    val componentKey: String = "$packageName/$activityName"

    val componentName: ComponentName = ComponentName(packageName, activityName)

    val indexLetter: Char = run {
        val first = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
        if (first in 'A'..'Z') first else '#'
    }
}
