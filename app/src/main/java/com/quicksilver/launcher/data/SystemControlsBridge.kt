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
import androidx.core.content.ContextCompat
import com.quicksilver.launcher.model.NetworkKind
import com.quicksilver.launcher.model.RingerState
import com.quicksilver.launcher.model.SystemStatusState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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

    private val _statusState = MutableStateFlow(SystemStatusState())
    val statusState: StateFlow<SystemStatusState> = _statusState.asStateFlow()

    private var isStarted = false
    private var torchCameraId: String? = null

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
            isStarted = true
        }
        refreshSnapshot()
    }

    fun stop() {
        if (!isStarted) return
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

        _statusState.update {
            it.copy(
                networkKind = kind,
                isWifiEnabled = wifiOn,
                isMobileDataEnabled = mobileDataOn
            )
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
        val brightness = try {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
        } catch (_: Throwable) {
            128
        }
        val brightFrac = (brightness / 255f).coerceIn(0f, 1f)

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
        try {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            _statusState.update { it.copy(mediaVolumeFraction = target.toFloat() / maxVol.toFloat()) }
        } catch (_: Throwable) {
        }
    }

    fun setBrightness(fraction: Float) {
        val clamped = fraction.coerceIn(0.02f, 1f)
        if (!Settings.System.canWrite(context)) {
            openWriteSettingsPermission()
            return
        }
        try {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                (clamped * 255f).roundToInt().coerceIn(5, 255)
            )
            _statusState.update {
                it.copy(brightnessFraction = clamped, canWriteBrightness = true)
            }
        } catch (_: Throwable) {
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
        try {
            val intent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            openActionSettings(Settings.ACTION_WIFI_SETTINGS)
        }
    }

    fun openMobileDataPanel() {
        try {
            val intent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            openActionSettings(Settings.ACTION_DATA_ROAMING_SETTINGS)
        }
    }

    fun openBluetoothSettings() = openActionSettings(Settings.ACTION_BLUETOOTH_SETTINGS)

    fun openSystemSettings() = openActionSettings(Settings.ACTION_SETTINGS)

    private fun openActionSettings(action: String) {
        try {
            context.startActivity(Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        } catch (_: Throwable) {
        }
    }
}
