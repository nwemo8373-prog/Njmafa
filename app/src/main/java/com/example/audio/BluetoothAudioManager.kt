package com.example.audio

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.domain.model.BluetoothAudioDevice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AudioRouteState(
    val activeRouteName: String = "Phone Speaker",
    val isBluetoothConnected: Boolean = false,
    val isWiredHeadsetConnected: Boolean = false,
    val connectedDevices: List<BluetoothAudioDevice> = emptyList(),
    val hasBluetoothConnectPermission: Boolean = true,
)

class BluetoothAudioManager(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val _routeState = MutableStateFlow(AudioRouteState())
    val routeState: StateFlow<AudioRouteState> = _routeState.asStateFlow()

    private var onBecomingNoisyCallback: (() -> Unit)? = null
    private var onBluetoothReconnectedCallback: (() -> Unit)? = null
    private var wasBluetoothConnected = false

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            refreshDevices()
            if (!wasBluetoothConnected && _routeState.value.isBluetoothConnected) {
                onBluetoothReconnectedCallback?.invoke()
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            refreshDevices()
        }
    }

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                onBecomingNoisyCallback?.invoke()
            }
        }
    }

    private var registered = false

    fun startMonitoring(
        onBecomingNoisy: () -> Unit,
        onBluetoothReconnected: () -> Unit,
    ) {
        onBecomingNoisyCallback = onBecomingNoisy
        onBluetoothReconnectedCallback = onBluetoothReconnected
        if (!registered) {
            audioManager.registerAudioDeviceCallback(deviceCallback, null)
            ContextCompat.registerReceiver(
                context,
                noisyReceiver,
                IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            registered = true
        }
        refreshDevices()
    }

    fun stopMonitoring() {
        if (registered) {
            runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
            runCatching { context.unregisterReceiver(noisyReceiver) }
            registered = false
        }
    }

    fun hasBluetoothPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun refreshDevices() {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val btDevices = mutableListOf<BluetoothAudioDevice>()
        var hasBt = false
        var hasWired = false
        var activeName = "Phone Speaker"

        outputs.forEach { info ->
            when (info.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
                AudioDeviceInfo.TYPE_BLE_HEADSET,
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> {
                    hasBt = true
                    val label = info.productName?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Bluetooth Audio Device"
                    val kind = when (info.type) {
                        AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER -> "LE Audio / TWS"
                        AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> "Bluetooth Hands-Free"
                        else -> "Bluetooth A2DP Stereo"
                    }
                    activeName = label
                    btDevices += BluetoothAudioDevice(
                        id = "${info.id}",
                        name = label,
                        deviceType = kind,
                        isConnected = true,
                        supportsHighRes = info.sampleRates.any { it >= 48000 },
                    )
                }

                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET -> {
                    hasWired = true
                    if (!hasBt) {
                        activeName = info.productName?.toString()?.takeIf { it.isNotBlank() }
                            ?: "Wired / USB Audio"
                    }
                }
            }
        }

        // Also check bonded Bluetooth adapter devices only when permission is granted on API 31+
        val canReadBonded = hasBluetoothPermission()
        if (canReadBonded && btDevices.isEmpty()) {
            runCatching {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                val adapter: BluetoothAdapter? = btManager?.adapter
                @Suppress("MissingPermission")
                adapter?.bondedDevices?.forEach { bonded ->
                    btDevices += BluetoothAudioDevice(
                        id = bonded.address ?: bonded.name ?: "bt",
                        name = bonded.name ?: "Paired Bluetooth Device",
                        deviceType = "Paired (Disconnected)",
                        isConnected = false,
                        supportsHighRes = false,
                    )
                }
            }
        }

        wasBluetoothConnected = _routeState.value.isBluetoothConnected
        _routeState.value = AudioRouteState(
            activeRouteName = activeName,
            isBluetoothConnected = hasBt,
            isWiredHeadsetConnected = hasWired,
            connectedDevices = btDevices.distinctBy { it.name to it.isConnected },
            hasBluetoothConnectPermission = canReadBonded,
        )
    }
}
