package com.quicksilver.launcher

import android.provider.Settings
import com.quicksilver.launcher.data.SystemControlsBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SamsungSystemUiTest {

    @Test
    fun isSamsungDeviceMatchesCaseInsensitively() {
        assertTrue(SystemControlsBridge.isSamsungDevice("samsung"))
        assertTrue(SystemControlsBridge.isSamsungDevice("Samsung"))
        assertFalse(SystemControlsBridge.isSamsungDevice("Google"))
    }

    @Test
    fun normalizeBrightnessPrefersValidFloatScale() {
        assertEquals(0.42f, SystemControlsBridge.normalizeBrightnessFraction(0.42f, 255), 0.001f)
        assertEquals(0.0f, SystemControlsBridge.normalizeBrightnessFraction(0f, 128), 0.001f)
        assertEquals(1.0f, SystemControlsBridge.normalizeBrightnessFraction(1f, 50), 0.001f)
    }

    @Test
    fun normalizeBrightnessFallsBackTo8Bit10BitAnd12BitIntScales() {
        assertEquals(128f / 255f, SystemControlsBridge.normalizeBrightnessFraction(-1f, 128), 0.001f)
        assertEquals(512f / 1023f, SystemControlsBridge.normalizeBrightnessFraction(-1f, 512), 0.001f)
        assertEquals(2048f / 4095f, SystemControlsBridge.normalizeBrightnessFraction(-1f, 2048), 0.001f)
    }

    @Test
    fun samsungConnectivityActionsAvoidBrokenRoamingFallbackFirst() {
        val wifiActions = SystemControlsBridge.internetSettingsActions(isSamsung = true)
        assertEquals(Settings.Panel.ACTION_WIFI, wifiActions.first())
        assertTrue(wifiActions.contains(Settings.ACTION_WIFI_SETTINGS))

        val dataActions = SystemControlsBridge.mobileDataSettingsActions(isSamsung = true)
        assertEquals(Settings.ACTION_DATA_USAGE_SETTINGS, dataActions.first())
        assertTrue(dataActions.contains(Settings.ACTION_NETWORK_OPERATOR_SETTINGS))
    }
}
