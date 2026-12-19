package com.aquadrive.launcher.vehicle

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import android.bluetooth.BluetoothManager as AndroidBluetoothManager

enum class ObdStatus { OFF, CONNECTING, CONNECTED, ERROR }

/**
 * Values are null when the ECU does not answer the PID. Nothing is ever simulated or guessed.
 */
data class ObdState(
    val status: ObdStatus = ObdStatus.OFF,
    val message: String = "",
    val speedKmh: Int? = null,
    val rpm: Int? = null,
    val coolantC: Int? = null,
    val voltage: Float? = null,
    val ambientC: Int? = null
)

/**
 * Minimal ELM327 client (Bluetooth SPP or Wi-Fi TCP) using standard Mode 01 PIDs.
 * Hybrids such as the Aqua shut the engine off while driving, so RPM = 0 is normal.
 */
class OBDManager(private val context: Context) {

    private class Link(val input: InputStream, val output: OutputStream, val closeable: Closeable)

    fun stream(transport: String, address: String): Flow<ObdState> = flow {
        while (currentCoroutineContext().isActive) {
            emit(ObdState(ObdStatus.CONNECTING, "Connecting to adapter…"))
            var link: Link? = null
            try {
                link = if (transport == "WIFI") openWifi(address) else openBluetooth(address)
                initAdapter(link)
                emit(ObdState(ObdStatus.CONNECTED, "Connected"))
                var last = ObdState(ObdStatus.CONNECTED, "Connected")
                var failures = 0
                while (currentCoroutineContext().isActive) {
                    val speed = query(link, "010D", "410D", 1)?.let { it[0] }
                    val rpm = query(link, "010C", "410C", 2)?.let { (it[0] * 256 + it[1]) / 4 }
                    val coolant = query(link, "0105", "4105", 1)?.let { it[0] - 40 }
                    val volts = query(link, "0142", "4142", 2)?.let { (it[0] * 256 + it[1]) / 1000f }
                    val ambient = query(link, "0146", "4146", 1)?.let { it[0] - 40 }
                    last = last.copy(speedKmh = speed, rpm = rpm, coolantC = coolant, voltage = volts, ambientC = ambient)
                    emit(last)
                    if (speed == null && rpm == null && coolant == null && volts == null) {
                        if (++failures >= 5) throw IllegalStateException("Adapter not receiving data from the car")
                    } else failures = 0
                    delay(250)
                }
            } catch (e: SecurityException) {
                emit(ObdState(ObdStatus.ERROR, "Bluetooth permission missing"))
                delay(8000)
            } catch (e: Exception) {
                if (!currentCoroutineContext().isActive) break
                emit(ObdState(ObdStatus.ERROR, e.message ?: "Connection failed"))
                delay(5000)
            } finally {
                try { link?.closeable?.close() } catch (_: Exception) { }
            }
        }
    }.flowOn(Dispatchers.IO)

    // ---- transports ---------------------------------------------------------------------------

    @SuppressLint("MissingPermission")
    private fun openBluetooth(mac: String): Link {
        if (Build.VERSION.SDK_INT >= 31 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) throw SecurityException("BLUETOOTH_CONNECT")
        val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as AndroidBluetoothManager).adapter
            ?: throw IllegalStateException("No Bluetooth on this device")
        if (!adapter.isEnabled) throw IllegalStateException("Bluetooth is off")
        if (!BluetoothAdapter.checkBluetoothAddress(mac)) throw IllegalStateException("Choose an OBD adapter in Settings")
        val device = adapter.getRemoteDevice(mac)
        adapter.cancelDiscovery()
        val socket: BluetoothSocket = device.createRfcommSocketToServiceRecord(SPP)
        try {
            socket.connect()
        } catch (e: Exception) {
            socket.close()
            throw IllegalStateException("Could not reach adapter (is it plugged in and paired?)")
        }
        return Link(socket.inputStream, socket.outputStream, socket)
    }

    private fun openWifi(hostPort: String): Link {
        val parts = hostPort.trim().split(":")
        val host = parts.getOrNull(0).orEmpty().ifBlank { "192.168.0.10" }
        val port = parts.getOrNull(1)?.toIntOrNull() ?: 35000
        val socket = Socket()
        try {
            socket.connect(InetSocketAddress(host, port), 5000)
        } catch (e: Exception) {
            socket.close()
            throw IllegalStateException("Could not reach $host:$port (join the adapter's Wi-Fi first)")
        }
        return Link(socket.getInputStream(), socket.getOutputStream(), socket)
    }

    // ---- protocol -----------------------------------------------------------------------------

    private suspend fun initAdapter(link: Link) {
        for (cmd in listOf("ATZ", "ATE0", "ATL0", "ATS0", "ATH0", "ATSP0")) {
            send(link, cmd, if (cmd == "ATZ") 3000 else 1500)
        }
        // Wakes the bus and lets the adapter auto-detect the protocol.
        send(link, "0100", 8000)
    }

    /** Returns the data bytes of a Mode 01 answer, or null if the ECU did not answer this PID. */
    private suspend fun query(link: Link, cmd: String, expect: String, bytes: Int): IntArray? {
        val raw = send(link, cmd, 1500).uppercase().replace("\\s".toRegex(), "")
        val i = raw.indexOf(expect)
        if (i < 0) return null
        val hex = raw.substring(i + expect.length)
        if (hex.length < bytes * 2) return null
        return try {
            IntArray(bytes) { hex.substring(it * 2, it * 2 + 2).toInt(16) }
        } catch (_: NumberFormatException) {
            null
        }
    }

    private suspend fun send(link: Link, cmd: String, timeoutMs: Long): String {
        while (link.input.available() > 0) link.input.read() // drain stale bytes
        link.output.write((cmd + "\r").toByteArray())
        link.output.flush()
        val sb = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (link.input.available() > 0) {
                val c = link.input.read()
                if (c < 0) throw IllegalStateException("Adapter closed the connection")
                if (c.toChar() == '>') break
                sb.append(c.toChar())
            } else delay(15)
        }
        return sb.toString()
    }

    private companion object {
        val SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
