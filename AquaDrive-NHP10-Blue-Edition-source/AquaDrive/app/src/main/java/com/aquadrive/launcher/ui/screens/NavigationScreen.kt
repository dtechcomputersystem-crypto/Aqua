package com.aquadrive.launcher.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aquadrive.launcher.data.SettingsEntity
import com.aquadrive.launcher.ui.components.InfoTile
import com.aquadrive.launcher.ui.components.PKG_ANDROID_AUTO
import com.aquadrive.launcher.ui.components.PKG_MAPS
import com.aquadrive.launcher.ui.components.PKG_WAZE
import com.aquadrive.launcher.ui.components.Panel
import com.aquadrive.launcher.ui.components.SectionTitle
import com.aquadrive.launcher.ui.components.TouchButton
import com.aquadrive.launcher.ui.components.isInstalled
import com.aquadrive.launcher.ui.components.launchPackage
import com.aquadrive.launcher.ui.components.openUri
import com.aquadrive.launcher.ui.theme.LocalPalette
import com.aquadrive.launcher.ui.theme.WarnAmber
import com.aquadrive.launcher.vehicle.GpsState

@Composable
fun NavigationScreen(settings: SettingsEntity, gps: GpsState, onRememberDestination: (String) -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    var destination by remember { mutableStateOf(settings.lastDestination) }
    var status by remember { mutableStateOf("Ready") }
    val mapsInstalled = ctx.isInstalled(PKG_MAPS)
    val wazeInstalled = ctx.isInstalled(PKG_WAZE)

    fun goMaps() {
        val q = destination.trim()
        if (q.isEmpty()) { status = "Enter a destination first"; return }
        onRememberDestination(q)
        val ok = ctx.openUri("google.navigation:q=${Uri.encode(q)}", PKG_MAPS)
        status = if (ok) "Navigation started in Google Maps → $q" else "Could not open a maps app"
    }

    fun goWaze() {
        val q = destination.trim()
        if (!wazeInstalled) { status = "Waze is not installed"; return }
        if (q.isNotEmpty()) onRememberDestination(q)
        val uri = if (q.isEmpty()) "waze://" else "waze://?q=${Uri.encode(q)}&navigate=yes"
        status = if (ctx.openUri(uri, PKG_WAZE)) (if (q.isEmpty()) "Waze opened" else "Navigation started in Waze → $q") else "Could not open Waze"
    }

    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(Modifier.weight(1.2f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
                Text("Navigate", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = destination, onValueChange = { destination = it },
                    label = { Text("Destination or address") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { goMaps() })
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TouchButton(Icons.Rounded.Navigation, { goMaps() }, Modifier.weight(1f), label = "Google Maps", size = 64.dp)
                    TouchButton(Icons.Rounded.DirectionsCar, { goWaze() }, Modifier.weight(1f), label = "Waze", size = 64.dp)
                    TouchButton(
                        Icons.Rounded.Map,
                        {
                            val lat = gps.latitude; val lon = gps.longitude
                            val ok = if (lat != null && lon != null) ctx.openUri("geo:$lat,$lon?z=16", PKG_MAPS) else ctx.launchPackage(PKG_MAPS)
                            status = if (ok) "Map opened" else "No maps app found"
                        },
                        Modifier.weight(1f), label = "Open map", size = 64.dp
                    )
                    TouchButton(
                        Icons.Rounded.Explore,
                        {
                            status = if (ctx.launchPackage(PKG_ANDROID_AUTO)) "Android Auto opened"
                            else "Android Auto is not installed on this head unit"
                        },
                        Modifier.weight(1f), label = "Android Auto", size = 64.dp
                    )
                }
                SectionTitle("Navigation status")
                Text(status, color = p.text, fontSize = 15.sp)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Google Maps: ${if (mapsInstalled) "installed" else "not installed"}   ·   " +
                        "Waze: ${if (wazeInstalled) "installed" else "not installed"}   ·   " +
                        "Android Auto: ${if (ctx.isInstalled(PKG_ANDROID_AUTO)) "installed" else "not installed"}",
                    color = p.subtext, fontSize = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Turn-by-turn guidance runs inside the navigation app; Aqua Drive launches it and cannot read its live route.",
                    color = p.subtext, fontSize = 12.sp
                )
            }
        }
        Panel(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("GPS", color = p.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                val state = when {
                    !gps.hasPermission -> "Location permission not granted"
                    !gps.providerEnabled -> "GPS is switched off in Android settings"
                    gps.fix -> "Fix acquired"
                    else -> "Searching for satellites…"
                }
                Text(state, color = if (gps.fix) p.accent2 else WarnAmber, fontSize = 15.sp)
                InfoTile(Icons.Rounded.Explore, "Satellites in fix", if (gps.hasPermission) gps.satellitesUsed.toString() else "--", Modifier.fillMaxWidth())
                InfoTile(Icons.Rounded.Map, "Latitude", gps.latitude?.let { "%.5f".format(it) } ?: "--", Modifier.fillMaxWidth())
                InfoTile(Icons.Rounded.Map, "Longitude", gps.longitude?.let { "%.5f".format(it) } ?: "--", Modifier.fillMaxWidth())
                InfoTile(Icons.Rounded.Navigation, "Accuracy", gps.accuracyM?.let { "±%.0f m".format(it) } ?: "--", Modifier.fillMaxWidth())
            }
        }
    }
}
