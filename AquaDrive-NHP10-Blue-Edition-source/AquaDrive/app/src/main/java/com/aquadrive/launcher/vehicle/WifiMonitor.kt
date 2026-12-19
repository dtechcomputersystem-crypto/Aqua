package com.aquadrive.launcher.vehicle

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class WifiState(val connected: Boolean = false)

class WifiMonitor(private val context: Context) {
    fun state(): Flow<WifiState> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val active = mutableSetOf<Network>()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { active += network; trySend(WifiState(true)) }
            override fun onLost(network: Network) { active -= network; trySend(WifiState(active.isNotEmpty())) }
        }
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        trySend(WifiState(false))
        try {
            cm.registerNetworkCallback(request, cb)
        } catch (_: SecurityException) {
        }
        awaitClose {
            try { cm.unregisterNetworkCallback(cb) } catch (_: IllegalArgumentException) { }
        }
    }
}
