package com.quicksilver.launcher

import android.telephony.TelephonyManager
import com.quicksilver.launcher.data.SystemControlsBridge
import org.junit.Assert.assertEquals
import org.junit.Test

class CellularTagTest {

    @Test
    fun mapsCellularGenerationsAndUnavailableFallback() {
        assertEquals("5G", SystemControlsBridge.mapCellularTag(TelephonyManager.NETWORK_TYPE_NR))
        assertEquals("5G", SystemControlsBridge.mapCellularTag(TelephonyManager.NETWORK_TYPE_LTE, overrideNetworkType = 3))
        assertEquals("4G", SystemControlsBridge.mapCellularTag(TelephonyManager.NETWORK_TYPE_LTE))
        assertEquals("H+", SystemControlsBridge.mapCellularTag(TelephonyManager.NETWORK_TYPE_HSPAP))
        assertEquals("3G", SystemControlsBridge.mapCellularTag(TelephonyManager.NETWORK_TYPE_HSDPA))
        assertEquals("3G", SystemControlsBridge.mapCellularTag(TelephonyManager.NETWORK_TYPE_UMTS))
        assertEquals(":(", SystemControlsBridge.mapCellularTag(TelephonyManager.NETWORK_TYPE_UNKNOWN))
    }
}
