package com.aura.ai.device.context.providers

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.aura.ai.device.context.ConnectivityContext
import com.aura.ai.device.context.ConnectivityState
import com.aura.ai.device.context.NetworkContext

class NetworkContextProvider(private val context: Context) {

    fun readNetwork(): NetworkContext {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return NetworkContext()

        val network = cm.activeNetwork ?: return NetworkContext()
        val caps = cm.getNetworkCapabilities(network) ?: return NetworkContext()

        val wifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val cellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val ethernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)

        val transport = when {
            wifi -> "WIFI"
            cellular -> "CELLULAR"
            ethernet -> "ETHERNET"
            else -> "OTHER"
        }

        val validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)

        return NetworkContext(
            transport = transport,
            wifiConnected = wifi,
            cellularConnected = cellular,
            validated = validated,
            metered = metered
        )
    }

    fun readConnectivity(): ConnectivityContext {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return ConnectivityContext(ConnectivityState.UNKNOWN.name)

        val network = cm.activeNetwork ?: return ConnectivityContext(ConnectivityState.OFFLINE.name)
        val caps = cm.getNetworkCapabilities(network)
            ?: return ConnectivityContext(ConnectivityState.OFFLINE.name)

        val state = when {
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> ConnectivityState.ONLINE
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> ConnectivityState.LIMITED
            else -> ConnectivityState.OFFLINE
        }

        return ConnectivityContext(state = state.name)
    }
}
