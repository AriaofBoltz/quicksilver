package com.quicksilver.launcher.model

import androidx.compose.runtime.Immutable

enum class NetworkKind(val tag: String) {
    WIFI("WIFI"),
    CELLULAR("CELL"),
    OFFLINE("OFF")
}

enum class RingerState(val tag: String) {
    RING("RING"),
    VIBRATE("VIB"),
    SILENT("MUTE")
}

@Immutable
data class SystemStatusState(
    val networkKind: NetworkKind = NetworkKind.OFFLINE,
    val cellularTag: String = ":(",
    val isWifiEnabled: Boolean = false,
    val isMobileDataEnabled: Boolean = false,
    val isBluetoothEnabled: Boolean = false,
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val ringerState: RingerState = RingerState.RING,
    val isTorchOn: Boolean = false,
    val mediaVolumeFraction: Float = 0.5f,
    val brightnessFraction: Float = 0.5f,
    val canWriteBrightness: Boolean = false
)
