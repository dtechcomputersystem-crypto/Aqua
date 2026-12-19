package com.aquadrive.launcher.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aquadrive.launcher.data.SettingsEntity
import com.aquadrive.launcher.ui.components.Panel
import com.aquadrive.launcher.ui.components.SectionTitle
import com.aquadrive.launcher.ui.theme.LocalPalette
import com.aquadrive.launcher.ui.theme.WallpaperNames
import com.aquadrive.launcher.ui.theme.wallpaperBrush
import com.aquadrive.launcher.vehicle.BtDeviceInfo

@Composable
fun SettingsScreen(
    settings: SettingsEntity,
    resumeTick: Int,
    bondedDevices: () -> List<BtDeviceInfo>,
    hasNotificationAccess: () -> Boolean,
    onChange: ((SettingsEntity) -> SettingsEntity) -> Unit,
    onResetTrip: () -> Unit
) {
    val p = LocalPalette.current
    val ctx = LocalContext.current

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {
            }
            onChange { it.copy(vehicleImageUri = uri.toString()) }
        }
    }

    fun open(action: String, newTask: Boolean = true) {
        try {
            ctx.startActivity(Intent(action).apply { if (newTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) })
        } catch (_: Exception) {
        }
    }

    Panel(Modifier.fillMaxSize().padding(12.dp)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {

            // ---- Appearance --------------------------------------------------------------------
            SectionTitle("Appearance · Blue Edition")
            Text("Day / Night mode", color = p.text, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("NIGHT" to "Night", "DAY" to "Day", "AUTO" to "Auto (06:00–18:00)").forEach { (key, label) ->
                    FilterChip(selected = settings.themeMode == key, onClick = { onChange { it.copy(themeMode = key) } }, label = { Text(label) })
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Brightness  ${(settings.brightness * 100).toInt()}%", color = p.text, fontSize = 15.sp)
            Slider(
                value = settings.brightness, onValueChange = { v -> onChange { it.copy(brightness = v) } },
                valueRange = 0.1f..1f, modifier = Modifier.fillMaxWidth(0.7f)
            )
            Text("Wallpaper", color = p.text, fontSize = 15.sp)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WallpaperNames.forEachIndexed { index, name ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.width(120.dp).height(68.dp).clip(RoundedCornerShape(12.dp))
                                .background(wallpaperBrush(index))
                                .border(
                                    if (settings.wallpaper == index) 3.dp else 1.dp,
                                    if (settings.wallpaper == index) p.accent2 else p.subtext.copy(alpha = 0.4f),
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onChange { it.copy(wallpaper = index) } }
                        )
                        Text(name, color = p.subtext, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Speedometer units", color = p.text, fontSize = 15.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.speedUnit == "KMH", onClick = { onChange { it.copy(speedUnit = "KMH") } }, label = { Text("km/h") })
                FilterChip(selected = settings.speedUnit == "MPH", onClick = { onChange { it.copy(speedUnit = "MPH") } }, label = { Text("mph") })
            }

            // ---- Vehicle image -----------------------------------------------------------------
            SectionTitle("Vehicle image")
            Text(
                if (settings.vehicleImageUri == null) "Using the bundled Toyota Aqua NHP10 Blue image" else "Using your custom image",
                color = p.subtext, fontSize = 13.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { pickImage.launch(arrayOf("image/*")) }) { Text("Choose image…") }
                OutlinedButton(onClick = { onChange { it.copy(vehicleImageUri = null) } }) { Text("Use Aqua NHP10 Blue") }
            }

            // ---- Startup -----------------------------------------------------------------------
            SectionTitle("Startup")
            SwitchRow("Start dashboard when the head unit boots", settings.autoStart) { v -> onChange { it.copy(autoStart = v) } }
            SwitchRow("Keep screen on", settings.keepScreenOn) { v -> onChange { it.copy(keepScreenOn = v) } }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { open(Settings.ACTION_HOME_SETTINGS) }) { Text("Set as default launcher") }
                OutlinedButton(onClick = {
                    try {
                        ctx.startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    } catch (_: Exception) {
                    }
                }) { Text("Allow boot start (display over apps)") }
            }
            Text(
                "Android 10+ blocks apps from opening themselves at boot. Either make Aqua Drive the default launcher or allow “display over other apps”.",
                color = p.subtext, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)
            )

            // ---- Vehicle integration -----------------------------------------------------------
            SectionTitle("Vehicle data (ELM327 OBD-II)")
            SwitchRow("Use OBD-II adapter for speed / RPM / voltage", settings.obdEnabled) { v -> onChange { it.copy(obdEnabled = v) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.obdTransport == "BT", onClick = { onChange { it.copy(obdTransport = "BT") } }, label = { Text("Bluetooth") })
                FilterChip(selected = settings.obdTransport == "WIFI", onClick = { onChange { it.copy(obdTransport = "WIFI") } }, label = { Text("Wi-Fi") })
            }
            Spacer(Modifier.height(6.dp))
            if (settings.obdTransport == "BT") {
                val devices = remember(resumeTick) { bondedDevices() }
                Text(
                    "Adapter: " + (settings.obdDeviceName.ifBlank { "none selected" }),
                    color = p.text, fontSize = 14.sp
                )
                if (devices.isEmpty()) {
                    Text(
                        "No paired Bluetooth devices found. Pair the ELM327 adapter in Android Bluetooth settings first (PIN is usually 1234 or 0000).",
                        color = p.subtext, fontSize = 12.sp
                    )
                    OutlinedButton(onClick = { open(Settings.ACTION_BLUETOOTH_SETTINGS) }) { Text("Open Bluetooth settings") }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        devices.forEach { d ->
                            FilterChip(
                                selected = settings.obdAddress == d.address,
                                onClick = { onChange { it.copy(obdAddress = d.address, obdDeviceName = d.name) } },
                                label = { Text("${d.name}  (${d.address})") }
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = settings.obdAddress, onValueChange = { v -> onChange { it.copy(obdAddress = v, obdDeviceName = v) } },
                    label = { Text("Adapter address, e.g. 192.168.0.10:35000") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(0.7f)
                )
                Text("Connect the head unit to the adapter's Wi-Fi network first.", color = p.subtext, fontSize = 12.sp)
            }

            // ---- Media / trip ------------------------------------------------------------------
            SectionTitle("Music & trip")
            val access = remember(resumeTick) { hasNotificationAccess() }
            Text(
                if (access) "Notification access: granted (track info and artwork enabled)"
                else "Notification access: not granted (track info and artwork unavailable)",
                color = if (access) p.accent2 else p.subtext, fontSize = 13.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 6.dp)) {
                OutlinedButton(onClick = { open(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }) { Text("Notification access") }
                OutlinedButton(onClick = onResetTrip) { Text("Reset trip counter") }
            }

            SectionTitle("About")
            Text("Aqua Drive – NHP10 Blue Edition · v1.0.0 · com.aquadrive.launcher", color = p.subtext, fontSize = 12.sp)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth(0.8f).padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = p.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
