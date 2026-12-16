package com.quicksilver.launcher

import com.quicksilver.launcher.data.NotificationRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationFormattingTest {

    @Test
    fun formatsRelativeTimestampsConcise() {
        val now = 1_700_000_000_000L
        assertEquals("NOW", NotificationRepository.formatRelativeTime(now - 20_000L, now))
        assertEquals("5M", NotificationRepository.formatRelativeTime(now - 5 * 60_000L, now))
        assertEquals("2H", NotificationRepository.formatRelativeTime(now - 2 * 3_600_000L, now))
        assertEquals("3D", NotificationRepository.formatRelativeTime(now - 3 * 86_400_000L, now))
    }
}
