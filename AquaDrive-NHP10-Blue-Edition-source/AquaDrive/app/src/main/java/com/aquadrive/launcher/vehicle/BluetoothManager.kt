package com.aquadrive.launcher.vehicle

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import android.bluetooth.BluetoothManager as AndroidBluetoothManager

data class BtState(
    val supported: Boolean = true,
    val enabled: Boolean = false,
    val permissionGranted: Boolean = true,
    val connectedNames: List<String> = emptyList()
)

data class BtDeviceInfo(val name: String, val address: String)

class BluetoothManager(private val context: Context) {

    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? AndroidBluetoothManager)?.adapter

    fun hasConnectPermission(): Boolean =
        Build.VERSION.SDK_INT < 31 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun bondedDevices(): List<BtDeviceInfo> {
        if (adapter == null || !hasConnectPermission()) return emptyList()
        return try {
            adapter.bondedDevices.orEmpty()
                .map { BtDeviceInfo(it.name ?: it.address, it.address) }
                .sortedBy { it.name.lowercase() }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    private fun nameOf(device: BluetoothDevice): String = try {
        device.name ?: device.address
    } catch (_: SecurityException) {
        device.address
    }

    @Suppress("DEPRECATION")
    private fun deviceFrom(intent: Intent): BluetoothDevice? =
        if (Build.VERSION.SDK_INT >= 33)
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        else intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)

    @SuppressLint("MissingPermission")
    fun state(): Flow<BtState> = callbackFlow {
        if (adapter == null) {
            trySend(BtState(supported = false))
            awaitClose { }
            return@callbackFlow
        }
        val permitted = hasConnectPermission()
        val connected = linkedMapOf<String, String>() // address -> name

        fun push() {
            trySend(
                BtState(
                    supported = true,
                    enabled = adapter.isEnabled,
                    permissionGranted = permitted,
                    connectedNames = connected.values.toList()
                )
            )
        }
        push()

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                when (intent.action) {
                    BluetoothAdapter.ACTION_STATE_CHANGED -> {
                        if (!adapter.isEnabled) connected.clear()
                    }
                    BluetoothDevice.ACTION_ACL_CONNECTED -> deviceFrom(intent)?.let { connected[it.address] = nameOf(it) }
                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> deviceFrom(intent)?.let { connected.remove(it.address) }
                }
                push()
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)

        // Devices that were already connected before the launcher started.
        val proxies = mutableListOf<Pair<Int, BluetoothProfile>>()
        if (permitted) {
            for (profile in listOf(BluetoothProfile.HEADSET, BluetoothProfile.A2DP)) {
                adapter.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(p: Int, proxy: BluetoothProfile) {
                        proxies += p to proxy
                        try {
                            proxy.connectedDevices.forEach { connected[it.address] = nameOf(it) }
                        } catch (_: SecurityException) {
                        }
                        push()
                    }

                    override fun onServiceDisconnected(p: Int) = Unit
                }, profile)
            }
        }

        awaitClose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
            }
            proxies.forEach { (p, proxy) -> adapter.closeProfileProxy(p, proxy) }
        }
    }
}
