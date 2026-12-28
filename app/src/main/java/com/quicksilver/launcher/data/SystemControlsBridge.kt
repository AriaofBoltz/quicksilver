package com.quicksilver.launcher.data

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.telephony.TelephonyCallback
import android.telephony.TelephonyDisplayInfo
import android.telephony.TelephonyManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import com.quicksilver.launcher.model.NetworkKind
import com.quicksilver.launcher.model.RingerState
import com.quicksilver.launcher.model.SystemStatusState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Lifecycle-aware bridge providing live system telemetry (network, Wi-Fi, mobile data,
 * Bluetooth, battery, ringer mode, torch, volume, brightness) and Quick Access actions.
 */
class SystemControlsBridge(private val context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val bluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager =
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

    private val _statusState = MutableStateFlow(SystemStatusState())
    val statusState: StateFlow<SystemStatusState> = _statusState.asStateFlow()

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var volumeJob: Job? = null
    private var brightnessJob: Job? = null
    private var lastAppliedVolumeStep: Int? = null
    private var lastAppliedBrightnessValue: Int? = null
    private var brightnessModeManualSet = false

    private var isStarted = false
    private var torchCameraId: String? = null
    private var latestOverrideNetworkType: Int = 0
    private var telephonyCallback: Any? = null

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> updateBatteryFromIntent(intent)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> updateRingerState()
                BluetoothAdapter.ACTION_STATE_CHANGED -> updateBluetoothState()
                WifiManager.WIFI_STATE_CHANGED_ACTION -> updateNetworkAndRadios()
            }
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = updateNetworkAndRadios()
        override fun onLost(network: Network) = updateNetworkAndRadios()
        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = updateNetworkAndRadios()
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCameraId || torchCameraId == null) {
                _statusState.update { it.copy(isTorchOn = enabled) }
            }
        }
    }

    init {
        torchCameraId = findTorchCameraId()
    }

    fun start() {
        if (!isStarted) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(systemReceiver, filter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("DEPRECATION")
                context.registerReceiver(systemReceiver, filter)
            }
            try {
                connectivityManager.registerDefaultNetworkCallback(networkCallback)
            } catch (_: Throwable) {
            }
            try {
                cameraManager.registerTorchCallback(torchCallback, null)
            } catch (_: Throwable) {
            }
            registerTelephonyObserver()
            isStarted = true
        }
        refreshSnapshot()
    }

    fun stop() {
        if (!isStarted) return
        unregisterTelephonyObserver()
        try {
            context.unregisterReceiver(systemReceiver)
        } catch (_: Throwable) {
        }
        try {
            connectivityManager.unregisterNetworkCallback(networkCallback)
        } catch (_: Throwable) {
        }
        try {
            cameraManager.unregisterTorchCallback(torchCallback)
        } catch (_: Throwable) {
        }
        isStarted = false
    }

    fun refreshSnapshot() {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        if (batteryIntent != null) {
            updateBatteryFromIntent(batteryIntent)
        }
        updateNetworkAndRadios()
        updateBluetoothState()
        updateRingerState()
        updateAudioAndBrightness()
    }

    private fun findTorchCameraId(): String? {
        return try {
            cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val isBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && isBack
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun updateBatteryFromIntent(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else _statusState.value.batteryPercent
        _statusState.update { it.copy(batteryPercent = pct.coerceIn(0, 100), isCharging = charging) }
    }

    private fun updateNetworkAndRadios() {
        val kind = try {
            val active = connectivityManager.activeNetwork
            val caps = connectivityManager.getNetworkCapabilities(active)
            when {
                caps == null -> NetworkKind.OFFLINE
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkKind.WIFI
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkKind.CELLULAR
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkKind.WIFI
                else -> NetworkKind.OFFLINE
            }
        } catch (_: Throwable) {
            NetworkKind.OFFLINE
        }

        val wifiOn = try {
            wifiManager.isWifiEnabled
        } catch (_: Throwable) {
            kind == NetworkKind.WIFI
        }

        val mobileDataOn = try {
            Settings.Global.getInt(context.contentResolver, "mobile_data", 0) == 1
        } catch (_: Throwable) {
            kind == NetworkKind.CELLULAR
        }

        val cellularTag = resolveCellularTag(kind)

        _statusState.update {
            it.copy(
                networkKind = kind,
                cellularTag = cellularTag,
                isWifiEnabled = wifiOn,
                isMobileDataEnabled = mobileDataOn
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun resolveCellularTag(activeKind: NetworkKind): String {
        val tm = telephonyManager ?: return if (activeKind == NetworkKind.CELLULAR) "CELL" else ":("
        val hasPhonePerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasPhonePerm) {
            return if (activeKind == NetworkKind.CELLULAR) "CELL" else ":("
        }

        return try {
            if (tm.simState != TelephonyManager.SIM_STATE_READY) {
                ":("
            } else {
                val dataType = tm.dataNetworkType
                mapCellularTag(dataType, latestOverrideNetworkType)
            }
        } catch (_: Throwable) {
            if (activeKind == NetworkKind.CELLULAR) "CELL" else ":("
        }
    }

    private fun registerTelephonyObserver() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val tm = telephonyManager ?: return
        if (ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_PHONE_STATE
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        try {
            val cb = DisplayInfoCallback { overrideType ->
                latestOverrideNetworkType = overrideType
                updateNetworkAndRadios()
            }
            tm.registerTelephonyCallback(context.mainExecutor, cb)
            telephonyCallback = cb
        } catch (_: Throwable) {
        }
    }

    private fun unregisterTelephonyObserver() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val tm = telephonyManager ?: return
        val cb = telephonyCallback as? TelephonyCallback ?: return
        try {
            tm.unregisterTelephonyCallback(cb)
        } catch (_: Throwable) {
        }
        telephonyCallback = null
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private class DisplayInfoCallback(
        private val onChanged: (Int) -> Unit
    ) : TelephonyCallback(), TelephonyCallback.DisplayInfoListener {
        override fun onDisplayInfoChanged(telephonyDisplayInfo: TelephonyDisplayInfo) {
            onChanged(telephonyDisplayInfo.overrideNetworkType)
        }
    }

    private fun updateBluetoothState() {
        val btOn = try {
            bluetoothManager?.adapter?.isEnabled == true
        } catch (_: SecurityException) {
            _statusState.value.isBluetoothEnabled
        } catch (_: Throwable) {
            false
        }
        _statusState.update { it.copy(isBluetoothEnabled = btOn) }
    }

    private fun updateRingerState() {
        val state = when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> RingerState.VIBRATE
            AudioManager.RINGER_MODE_SILENT -> RingerState.SILENT
            else -> RingerState.RING
        }
        _statusState.update { it.copy(ringerState = state) }
    }

    private fun updateAudioAndBrightness() {
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volFrac = (curVol.toFloat() / maxVol.toFloat()).coerceIn(0f, 1f)

        val canWrite = Settings.System.canWrite(context)
        val floatBrightness = try {
            Settings.System.getFloat(context.contentResolver, SCREEN_BRIGHTNESS_FLOAT, -1f)
        } catch (_: Throwable) {
            -1f
        }
        val intBrightness = try {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        } catch (_: Throwable) {
            128
        }
        val brightFrac = normalizeBrightnessFraction(floatBrightness, intBrightness)

        _statusState.update {
            it.copy(
                mediaVolumeFraction = volFrac,
                brightnessFraction = brightFrac,
                canWriteBrightness = canWrite
            )
        }
    }

    fun toggleFlashlight() {
        val camId = torchCameraId ?: findTorchCameraId().also { torchCameraId = it } ?: return
        val next = !_statusState.value.isTorchOn
        try {
            cameraManager.setTorchMode(camId, next)
            _statusState.update { it.copy(isTorchOn = next) }
        } catch (_: Throwable) {
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun toggleBluetooth() {
        val adapter = bluetoothManager?.adapter
        if (adapter == null) {
            openBluetoothSettings()
            return
        }

        val hasConnectPerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED

        val currentlyEnabled = try {
            adapter.isEnabled
        } catch (_: Throwable) {
            _statusState.value.isBluetoothEnabled
        }

        if (!currentlyEnabled) {
            if (hasConnectPerm) {
                try {
                    if (adapter.enable()) {
                        _statusState.update { it.copy(isBluetoothEnabled = true) }
                        return
                    }
                } catch (_: Throwable) {
                }
            }
            try {
                context.startActivity(
                    Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Throwable) {
            }
        } else {
            if (hasConnectPerm) {
                try {
                    if (adapter.disable()) {
                        _statusState.update { it.copy(isBluetoothEnabled = false) }
                        return
                    }
                } catch (_: Throwable) {
                }
            }
            // In-place 1-tap system disable dialog instead of navigating to Bluetooth settings
            try {
                context.startActivity(
                    Intent("android.bluetooth.adapter.action.REQUEST_DISABLE").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            } catch (_: Throwable) {
            }
        }
    }

    fun cycleRingerMode() {
        val nextMode = when (_statusState.value.ringerState) {
            RingerState.RING -> AudioManager.RINGER_MODE_VIBRATE
            RingerState.VIBRATE -> AudioManager.RINGER_MODE_SILENT
            RingerState.SILENT -> AudioManager.RINGER_MODE_NORMAL
        }
        try {
            audioManager.ringerMode = nextMode
            updateRingerState()
        } catch (_: SecurityException) {
            try {
                audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL
                updateRingerState()
            } catch (_: Throwable) {
            }
        }
    }

    fun setMediaVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (clamped * maxVol).roundToInt().coerceIn(0, maxVol)
        if (target == lastAppliedVolumeStep) return
        lastAppliedVolumeStep = target
        _statusState.update { it.copy(mediaVolumeFraction = clamped) }
        volumeJob?.cancel()
        volumeJob = ioScope.launch {
            try {
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            } catch (_: Throwable) {
            }
        }
    }

    fun setBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.02f, 1f)
        if (!Settings.System.canWrite(context)) {
            openWriteSettingsPermission()
            return
        }
        val target = (clamped * 255f).roundToInt().coerceIn(5, 255)
        if (target == lastAppliedBrightnessValue) return
        lastAppliedBrightnessValue = target
        _statusState.update {
            it.copy(brightnessFraction = clamped, canWriteBrightness = true)
        }
        brightnessJob?.cancel()
        brightnessJob = ioScope.launch {
            try {
                if (!brightnessModeManualSet) {
                    Settings.System.putInt(
                        context.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                    )
                    brightnessModeManualSet = true
                }
                Settings.System.putInt(
                    context.contentResolver,
                    Settings.System.SCREEN_BRIGHTNESS,
                    target
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || isSamsungDevice()) {
                    try {
                        Settings.System.putFloat(
                            context.contentResolver,
                            SCREEN_BRIGHTNESS_FLOAT,
                            clamped
                        )
                    } catch (_: Throwable) {
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }

    fun openWriteSettingsPermission() {
        try {
            val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun openInternetPanel() {
        openFirstResolvableSettings(internetSettingsActions(isSamsungDevice()))
    }

    fun openMobileDataPanel() {
        openFirstResolvableSettings(mobileDataSettingsActions(isSamsungDevice()))
    }

    fun openBluetoothSettings() = openActionSettings(Settings.ACTION_BLUETOOTH_SETTINGS)

    fun openSystemSettings() = openActionSettings(Settings.ACTION_SETTINGS)

    private fun openFirstResolvableSettings(actions: List<String>) {
        for (action in actions) {
            try {
                context.startActivity(Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
                return
            } catch (_: Throwable) {
            }
        }
    }

    private fun openActionSettings(action: String) {
        try {
            context.startActivity(Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        } catch (_: Throwable) {
        }
    }

    companion object {
        private const val SCREEN_BRIGHTNESS_FLOAT = "screen_brightness_float"
        private const val OVERRIDE_NONE = 0
        private const val OVERRIDE_LTE_CA = 1
        private const val OVERRIDE_LTE_ADVANCED_PRO = 2
        private const val OVERRIDE_NR_NSA = 3
        private const val OVERRIDE_NR_NSA_MMWAVE = 4
        private const val OVERRIDE_NR_ADVANCED = 5

        internal fun isSamsungDevice(manufacturer: String = Build.MANUFACTURER): Boolean =
            manufacturer.equals("samsung", ignoreCase = true)

        internal fun normalizeBrightnessFraction(floatBrightness: Float, intBrightness: Int): Float {
            if (floatBrightness in 0f..1f) {
                return floatBrightness.coerceIn(0f, 1f)
            }
            val scale = when {
                intBrightness > 1023 -> 4095f
                intBrightness > 255 -> 1023f
                else -> 255f
            }
            return (intBrightness / scale).coerceIn(0f, 1f)
        }

        internal fun internetSettingsActions(isSamsung: Boolean): List<String> =
            if (isSamsung) {
                listOf(
                    Settings.Panel.ACTION_WIFI,
                    Settings.ACTION_WIFI_SETTINGS,
                    Settings.Panel.ACTION_INTERNET_CONNECTIVITY
                )
            } else {
                listOf(
                    Settings.Panel.ACTION_INTERNET_CONNECTIVITY,
                    Settings.ACTION_WIFI_SETTINGS
                )
            }

        internal fun mobileDataSettingsActions(isSamsung: Boolean): List<String> =
            if (isSamsung) {
                listOf(
                    Settings.ACTION_DATA_USAGE_SETTINGS,
                    Settings.ACTION_NETWORK_OPERATOR_SETTINGS,
                    Settings.ACTION_WIRELESS_SETTINGS,
                    Settings.ACTION_DATA_ROAMING_SETTINGS
                )
            } else {
                listOf(
                    Settings.Panel.ACTION_INTERNET_CONNECTIVITY,
                    Settings.ACTION_DATA_USAGE_SETTINGS,
                    Settings.ACTION_DATA_ROAMING_SETTINGS
                )
            }

        fun mapCellularTag(networkType: Int, overrideNetworkType: Int = OVERRIDE_NONE): String {
            if (overrideNetworkType == OVERRIDE_NR_NSA ||
                overrideNetworkType == OVERRIDE_NR_NSA_MMWAVE ||
                overrideNetworkType == OVERRIDE_NR_ADVANCED
            ) {
                return "5G"
            }
            if (overrideNetworkType == OVERRIDE_LTE_CA ||
                overrideNetworkType == OVERRIDE_LTE_ADVANCED_PRO
            ) {
                return "4G"
            }

            return when (networkType) {
                TelephonyManager.NETWORK_TYPE_NR -> "5G"
                TelephonyManager.NETWORK_TYPE_LTE -> "4G"
                TelephonyManager.NETWORK_TYPE_HSPAP -> "H+"
                TelephonyManager.NETWORK_TYPE_UMTS,
                TelephonyManager.NETWORK_TYPE_EVDO_0,
                TelephonyManager.NETWORK_TYPE_EVDO_A,
                TelephonyManager.NETWORK_TYPE_HSDPA,
                TelephonyManager.NETWORK_TYPE_HSUPA,
                TelephonyManager.NETWORK_TYPE_HSPA,
                TelephonyManager.NETWORK_TYPE_EVDO_B,
                TelephonyManager.NETWORK_TYPE_EHRPD,
                TelephonyManager.NETWORK_TYPE_TD_SCDMA -> "3G"
                TelephonyManager.NETWORK_TYPE_GPRS,
                TelephonyManager.NETWORK_TYPE_EDGE,
                TelephonyManager.NETWORK_TYPE_CDMA,
                TelephonyManager.NETWORK_TYPE_1xRTT,
                TelephonyManager.NETWORK_TYPE_IDEN,
                TelephonyManager.NETWORK_TYPE_GSM -> "2G"
                else -> ":("
            }
        }
    }
}
