package ca.eyeeh.app.probe

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class NetworkTransportInfo(
    val isConnected: Boolean,
    val label: String,
    val hasVpn: Boolean,
    val isMetered: Boolean
)

class NetworkTransportMonitor(context: Context) {
    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _transportInfo = MutableStateFlow(currentTransport())
    val transportInfo: StateFlow<NetworkTransportInfo> = _transportInfo.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _transportInfo.value = currentTransport()
        }

        override fun onLost(network: Network) {
            _transportInfo.value = currentTransport()
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            _transportInfo.value = currentTransport()
        }
    }

    init {
        runCatching {
            connectivityManager.registerDefaultNetworkCallback(callback)
        }
    }

    fun currentTransport(): NetworkTransportInfo {
        val activeNetwork = connectivityManager.activeNetwork
        val caps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
        if (caps == null) {
            return NetworkTransportInfo(
                isConnected = false,
                label = "Offline",
                hasVpn = false,
                isMetered = false
            )
        }
        val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val hasVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        val baseTransport = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Network"
        }
        val label = when {
            !hasInternet -> "Offline"
            hasVpn -> "VPN • $baseTransport"
            else -> baseTransport
        }
        return NetworkTransportInfo(
            isConnected = hasInternet,
            label = label,
            hasVpn = hasVpn,
            isMetered = connectivityManager.isActiveNetworkMetered
        )
    }
}
