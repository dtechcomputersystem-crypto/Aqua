package com.aquadrive.launcher.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothConnected
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aquadrive.launcher.data.SettingsEntity
import com.aquadrive.launcher.ui.Screen
import com.aquadrive.launcher.ui.VehicleState
import com.aquadrive.launcher.ui.components.InfoTile
import com.aquadrive.launcher.ui.components.PKG_ANDROID_AUTO
import com.aquadrive.launcher.ui.components.PKG_MAPS
import com.aquadrive.launcher.ui.components.PKG_WAZE
import com.aquadrive.launcher.ui.components.Panel
import com.aquadrive.launcher.ui.components.TouchButton
import com.aquadrive.launcher.ui.components.VehicleDisplay
import com.aquadrive.launcher.ui.components.formatDuration
import com.aquadrive.launcher.ui.components.isInstalled
import com.aquadrive.launcher.ui.components.launchPackage
import com.aquadrive.launcher.ui.theme.LocalPalette
import com.aquadrive.launcher.ui.theme.WarnAmber
import com.aquadrive.launcher.ui.theme.uiScale
import com.aquadrive.launcher.vehicle.BtState
import com.aquadrive.launcher.vehicle.GpsState
import com.aquadrive.launcher.vehicle.MediaState
import com.aquadrive.launcher.vehicle.WifiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    settings: SettingsEntity,
    vehicle: VehicleState,
    gps: GpsState,
    bt: BtState,
    wifi: WifiState,
    media: MediaState,
    onNavigate: (Screen) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusBar(vehicle, gps, bt, wifi)
        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // LEFT: speedometer + trip information
            Panel(Modifier.weight(1f).fillMaxHeight()) {
                Column(
                    Modifier.fillMaxSize().padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier.weight(1f).fillMaxWidth().clickable { onNavigate(Screen.Speedometer) },
                        contentAlignment = Alignment.Center
                    ) {
                        Speedometer(vehicle.speedKmh, settings.speedUnit, vehicle.speedSource, Modifier.fillMaxSize())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoTile(Icons.Rounded.Straighten, "Trip", tripText(vehicle.tripKm, settings.speedUnit), Modifier.weight(1f))
                        InfoTile(Icons.Rounded.Timer, "Drive time", formatDuration(vehicle.tripSeconds), Modifier.weight(1f))
                    }
                }
            }

            // CENTRE: vehicle illustration + live readings
            Panel(Modifier.weight(1.3f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "TOYOTA AQUA  ·  NHP10 BLUE EDITION",
                        color = LocalPalette.current.accent2, fontSize = (12 * uiScale()).sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                    VehicleDisplay(settings.vehicleImageUri, Modifier.weight(1f).fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InfoTile(
                            Icons.Rounded.BatteryChargingFull, "12V battery",
                            vehicle.voltage?.let { "%.1f V".format(it) } ?: "--", Modifier.weight(1f)
                        )
                        InfoTile(
                            Icons.Rounded.Thermostat, "Outside",
                            vehicle.outsideTempC?.let { "$it °C" } ?: "--", Modifier.weight(1f)
                        )
                        InfoTile(
                            if (gps.fix) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff, "GPS",
                            when {
                                !gps.hasPermission -> "No permission"
                                gps.fix -> "${gps.satellitesUsed} sat"
                                else -> "Searching"
                            },
                            Modifier.weight(1f),
                            valueColor = if (gps.fix) null else WarnAmber
                        )
                    }
                }
            }

            // RIGHT: music, navigation, shortcuts
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MusicCard(media, onPlayPause, onNext, onPrevious, onOpen = { onNavigate(Screen.Music) }, modifier = Modifier.weight(1.1f))
                NavigationCard(onNavigate, Modifier.weight(0.9f))
            }
        }
    }
}

@Composable
private fun StatusBar(vehicle: VehicleState, gps: GpsState, bt: BtState, wifi: WifiState) {
    val p = LocalPalette.current
    val s = uiScale()
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
    val time = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val date = remember(now) { SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now) }

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(time, color = p.text, fontSize = (34 * s).sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.width(12.dp))
        Text(date, color = p.subtext, fontSize = (15 * s).sp)
        Spacer(Modifier.weight(1f))
        StatusIcon(
            if (!bt.supported || !bt.enabled) Icons.Rounded.BluetoothDisabled
            else if (bt.connectedNames.isNotEmpty()) Icons.Rounded.BluetoothConnected else Icons.Rounded.Bluetooth,
            when {
                !bt.supported -> "N/A"
                !bt.enabled -> "Off"
                bt.connectedNames.isNotEmpty() -> bt.connectedNames.first()
                else -> "On"
            },
            active = bt.enabled && bt.connectedNames.isNotEmpty()
        )
        StatusIcon(
            if (wifi.connected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
            if (wifi.connected) "Connected" else "Off", active = wifi.connected
        )
        StatusIcon(
            if (gps.fix) Icons.Rounded.GpsFixed else Icons.Rounded.GpsOff,
            if (gps.fix) "Fix" else "No fix", active = gps.fix
        )
    }
}

@Composable
private fun StatusIcon(icon: ImageVector, label: String, active: Boolean) {
    val p = LocalPalette.current
    val s = uiScale()
    Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (active) p.accent2 else p.subtext, modifier = Modifier.size((22 * s).dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = if (active) p.text else p.subtext, fontSize = (12 * s).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.width((64 * s).dp))
    }
}

@Composable
private fun MusicCard(
    media: MediaState,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    Panel(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.clickable(onClick = onOpen), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(p.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    val art = media.art
                    if (art != null) Image(art.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(Icons.Rounded.MusicNote, null, tint = p.accent2, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        media.title ?: if (media.hasAccess) "Nothing playing" else "Music",
                        color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        media.artist ?: media.sourceApp ?: if (media.hasAccess) "Start a music app" else "Tap to enable track info",
                        color = p.subtext, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                TouchButton(Icons.Rounded.SkipPrevious, onPrevious, size = 52.dp)
                TouchButton(if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, onPlayPause, size = 60.dp, selected = true)
                TouchButton(Icons.Rounded.SkipNext, onNext, size = 52.dp)
            }
        }
    }
}

@Composable
private fun NavigationCard(onNavigate: (Screen) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    Panel(modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Row(Modifier.clickable { onNavigate(Screen.Navigation) }, verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Navigation, null, tint = p.accent2, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Navigation", color = p.text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Where to?", color = p.subtext, fontSize = 12.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TouchButton(Icons.Rounded.Map, { ctx.launchPackage(PKG_MAPS) }, Modifier.weight(1f), label = "Maps", size = 52.dp)
                TouchButton(Icons.Rounded.DirectionsCar, { ctx.launchPackage(PKG_WAZE) }, Modifier.weight(1f), label = "Waze", size = 52.dp)
                TouchButton(
                    Icons.Rounded.Apps,
                    { if (ctx.isInstalled(PKG_ANDROID_AUTO)) ctx.launchPackage(PKG_ANDROID_AUTO) else onNavigate(Screen.Apps) },
                    Modifier.weight(1f),
                    label = if (ctx.isInstalled(PKG_ANDROID_AUTO)) "Auto" else "Apps", size = 52.dp
                )
            }
        }
    }
}
