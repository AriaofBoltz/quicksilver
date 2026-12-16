package com.quicksilver.launcher.model

import java.util.Calendar

object DarkModeSchedule {
    const val START_HOUR = 19 // 7:00 PM
    const val END_HOUR = 21   // 9:00 PM

    fun isWithinScheduledWindow(hourOfDay: Int): Boolean {
        return hourOfDay in START_HOUR until END_HOUR
    }

    fun isCurrentlyScheduled(calendar: Calendar = Calendar.getInstance()): Boolean {
        return isWithinScheduledWindow(calendar.get(Calendar.HOUR_OF_DAY))
    }
}
