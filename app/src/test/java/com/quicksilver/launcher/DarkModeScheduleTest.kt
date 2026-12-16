package com.quicksilver.launcher

import com.quicksilver.launcher.model.DarkModeSchedule
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DarkModeScheduleTest {

    @Test
    fun darkModeActivatesAt7PmAndDisablesAt9Pm() {
        assertFalse(DarkModeSchedule.isWithinScheduledWindow(18))
        assertTrue(DarkModeSchedule.isWithinScheduledWindow(19))
        assertTrue(DarkModeSchedule.isWithinScheduledWindow(20))
        assertFalse(DarkModeSchedule.isWithinScheduledWindow(21))
        assertFalse(DarkModeSchedule.isWithinScheduledWindow(0))
        assertFalse(DarkModeSchedule.isWithinScheduledWindow(23))
    }
}
