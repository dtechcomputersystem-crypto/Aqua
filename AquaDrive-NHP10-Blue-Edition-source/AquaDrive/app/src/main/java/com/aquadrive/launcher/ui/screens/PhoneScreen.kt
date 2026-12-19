package com.aquadrive.launcher.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CallLog
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.CallMade
import androidx.compose.material.icons.rounded.CallMissed
import androidx.compose.material.icons.rounded.CallReceived
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.aquadrive.launcher.ui.components.Panel
import com.aquadrive.launcher.ui.components.TouchButton
import com.aquadrive.launcher.ui.theme.AlertRed
import com.aquadrive.launcher.ui.theme.LocalPalette
import com.aquadrive.launcher.vehicle.BtState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private data class CallEntry(val name: String, val number: String, val type: Int, val date: Long)

private fun readCalls(ctx: Context): List<CallEntry> {
    val out = mutableListOf<CallEntry>()
    try {
        ctx.contentResolver.query(
            CallLog.Calls.CONTENT_URI,
            arrayOf(CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE),
            null, null, "${CallLog.Calls.DATE} DESC"
        )?.use { c ->
            while (c.moveToNext() && out.size < 20) {
                val number = c.getString(0).orEmpty()
                out += CallEntry(c.getString(1)?.takeIf { it.isNotBlank() } ?: number.ifBlank { "Unknown" }, number, c.getInt(2), c.getLong(3))
            }
        }
    } catch (_: SecurityException) {
    }
    return out
}

@Composable
fun PhoneScreen(bt: BtState, onPermissionsChanged: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED)
    }
    var calls by remember { mutableStateOf(emptyList<CallEntry>()) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        onPermissionsChanged()
    }
    LaunchedEffect(granted) {
        calls = if (granted) withContext(Dispatchers.IO) { readCalls(ctx) } else emptyList()
    }

    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Phone", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        when {
                            !bt.supported || !bt.enabled -> Icons.Rounded.BluetoothDisabled
                            bt.connectedNames.isNotEmpty() -> Icons.Rounded.BluetoothConnected
                            else -> Icons.Rounded.Bluetooth
                        },
                        null, tint = if (bt.connectedNames.isNotEmpty()) p.accent2 else p.subtext, modifier = Modifier.size(36.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            when {
                                !bt.supported -> "Bluetooth not available"
                                !bt.enabled -> "Bluetooth is off"
                                bt.connectedNames.isEmpty() -> "No phone connected"
                                else -> "Connected"
                            },
                            color = p.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (!bt.permissionGranted) "Bluetooth permission needed" else bt.connectedNames.joinToString(", "),
                            color = p.subtext, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TouchButton(
                        Icons.Rounded.Phone,
                        { ctx.startActivity(Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                        Modifier.weight(1f), label = "Dialer", size = 64.dp
                    )
                    TouchButton(
                        Icons.Rounded.Bluetooth,
                        { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                        Modifier.weight(1f), label = "Pair phone", size = 64.dp
                    )
                }
            }
        }
        Panel(Modifier.weight(1.2f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text("Recent calls", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                when {
                    !granted -> {
                        Text("Allow call-log access to show recent calls. This is optional and read-only.", color = p.subtext, fontSize = 14.sp)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = { launcher.launch(Manifest.permission.READ_CALL_LOG) }) { Text("Allow call log") }
                    }
                    calls.isEmpty() -> Text("No recent calls.", color = p.subtext, fontSize = 14.sp)
                    else -> LazyColumn(Modifier.fillMaxSize()) {
                        items(calls) { call ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    if (call.number.isNotBlank())
                                        ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(call.number)}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val missed = call.type == CallLog.Calls.MISSED_TYPE || call.type == CallLog.Calls.REJECTED_TYPE
                                Icon(
                                    when (call.type) {
                                        CallLog.Calls.OUTGOING_TYPE -> Icons.Rounded.CallMade
                                        CallLog.Calls.INCOMING_TYPE -> Icons.Rounded.CallReceived
                                        else -> Icons.Rounded.CallMissed
                                    },
                                    null, tint = if (missed) AlertRed else p.accent2, modifier = Modifier.size(26.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(call.name, color = p.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(call.date)),
                                        color = p.subtext, fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
