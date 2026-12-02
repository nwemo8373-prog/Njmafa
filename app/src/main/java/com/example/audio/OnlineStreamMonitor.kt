package com.example.audio

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NetworkStatus(
    val isOnline: Boolean = true,
    val isWifi: Boolean = false,
)

class OnlineStreamMonitor(context: Context) {

    private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val _status = MutableStateFlow(readCurrentStatus())
    val status: StateFlow<NetworkStatus> = _status.asStateFlow()

    private var onReconnected: (() -> Unit)? = null

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val wasOffline = !_status.value.isOnline
            _status.value = readCurrentStatus()
            if (wasOffline && _status.value.isOnline) {
                onReconnected?.invoke()
            }
        }

        override fun onLost(network: Network) {
            _status.value = readCurrentStatus()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _status.value = readCurrentStatus()
        }
    }

    fun start(onNetworkRestored: () -> Unit) {
        onReconnected = onNetworkRestored
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(req, callback) }
        _status.value = readCurrentStatus()
    }

    fun stop() {
        runCatching { cm.unregisterNetworkCallback(callback) }
    }

    private fun readCurrentStatus(): NetworkStatus {
        val active = cm.activeNetwork ?: return NetworkStatus(isOnline = false, isWifi = false)
        val caps = cm.getNetworkCapabilities(active) ?: return NetworkStatus(isOnline = false, isWifi = false)
        val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        return NetworkStatus(isOnline = online, isWifi = wifi)
    }
}
