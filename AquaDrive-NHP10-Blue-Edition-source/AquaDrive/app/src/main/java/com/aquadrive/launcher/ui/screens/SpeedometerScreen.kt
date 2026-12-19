package com.aquadrive.launcher.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aquadrive.launcher.data.SettingsEntity
import com.aquadrive.launcher.ui.SpeedSource
import com.aquadrive.launcher.ui.VehicleState
import com.aquadrive.launcher.ui.components.InfoTile
import com.aquadrive.launcher.ui.components.Panel
import com.aquadrive.launcher.ui.components.formatDuration
import com.aquadrive.launcher.ui.theme.AlertRed
import com.aquadrive.launcher.ui.theme.LocalPalette
import com.aquadrive.launcher.vehicle.ObdStatus
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val KMH_TO_MPH = 0.621371f

fun displaySpeed(kmh: Float?, unit: String): Float? = kmh?.let { if (unit == "MPH") it * KMH_TO_MPH else it }

/** Digital + arc speedometer. Shows "--" when no real speed source is available. */
@Composable
fun Speedometer(
    speedKmh: Float?,
    unit: String,
    source: SpeedSource,
    modifier: Modifier = Modifier
) {
    val p = LocalPalette.current
    val shown = displaySpeed(speedKmh, unit)
    val maxValue = if (unit == "MPH") 125f else 200f
    val animated by animateFloatAsState(shown ?: 0f, tween(450), label = "speed")
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        val big = with(density) { (maxWidth * 0.26f).toSp() }
        val small = with(density) { (maxWidth * 0.06f).toSp() }
        val labelPaintColor = p.subtext.toArgb()

        Canvas(Modifier.fillMaxSize()) {
            val dim = size.minDimension
            val stroke = dim * 0.055f
            val inset = stroke / 2f + dim * 0.035f
            val center = Offset(size.width / 2f, size.height / 2f)
            val side = dim - 2 * inset
            val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)
            val arcSize = Size(side, side)
            val start = 150f
            val sweep = 240f
            val radius = side / 2f

            // track
            drawArc(p.accent.copy(alpha = 0.16f), start, sweep, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))

            // value arc (sweep gradient mapped onto the 150°..390° span)
            val frac = (animated / maxValue).coerceIn(0f, 1f)
            val brush = Brush.sweepGradient(
                colorStops = arrayOf(0f to p.accent2, 0.0833f to p.accent2, 0.4167f to p.accent, 1f to p.accent2),
                center = center
            )
            if (frac > 0.002f) {
                drawArc(brush, start, sweep * frac, false, topLeft, arcSize, alpha = 0.22f, style = Stroke(stroke * 1.9f, cap = StrokeCap.Round))
                drawArc(brush, start, sweep * frac, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }

            // ticks and labels
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = labelPaintColor
                textSize = dim * 0.045f
                textAlign = android.graphics.Paint.Align.CENTER
            }
            val steps = 40
            for (i in 0..steps) {
                val a = (start + sweep * i / steps) * PI / 180.0
                val major = i % 5 == 0
                val r1 = radius - stroke * 1.2f
                val r2 = r1 - dim * (if (major) 0.035f else 0.02f)
                drawLine(
                    color = if (major) p.text.copy(alpha = 0.85f) else p.subtext.copy(alpha = 0.5f),
                    start = Offset(center.x + (r1 * cos(a)).toFloat(), center.y + (r1 * sin(a)).toFloat()),
                    end = Offset(center.x + (r2 * cos(a)).toFloat(), center.y + (r2 * sin(a)).toFloat()),
                    strokeWidth = if (major) dim * 0.008f else dim * 0.004f
                )
                if (major && i % 10 == 0) {
                    val rt = r2 - dim * 0.045f
                    val label = (maxValue * i / steps).roundToInt().toString()
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        center.x + (rt * cos(a)).toFloat(),
                        center.y + (rt * sin(a)).toFloat() + paint.textSize / 3f,
                        paint
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = shown?.roundToInt()?.toString() ?: "--",
                color = if (shown == null) p.subtext else p.text,
                fontSize = big,
                fontWeight = FontWeight.Black
            )
            Text(if (unit == "MPH") "mph" else "km/h", color = p.accent2, fontSize = small, fontWeight = FontWeight.SemiBold)
            Text(
                when (source) {
                    SpeedSource.OBD -> "OBD-II"
                    SpeedSource.GPS -> "GPS"
                    SpeedSource.NONE -> "No speed source"
                },
                color = p.subtext, fontSize = with(density) { (maxWidth * 0.04f).toSp() }
            )
        }
    }
}

/** Full-screen gauge page: big speedometer plus every real vehicle reading that is available. */
@Composable
fun SpeedometerScreen(vehicle: VehicleState, settings: SettingsEntity, onResetTrip: () -> Unit) {
    val p = LocalPalette.current
    val unit = settings.speedUnit
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Panel(Modifier.weight(1.1f).fillMaxHeight()) {
            Speedometer(
                speedKmh = vehicle.speedKmh, unit = unit, source = vehicle.speedSource,
                modifier = Modifier.fillMaxSize().padding(16.dp)
            )
        }
        Panel(Modifier.weight(1f).fillMaxHeight()) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Vehicle data", color = p.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                val obdLine = when (vehicle.obdStatus) {
                    ObdStatus.OFF -> "OBD-II adapter: not enabled (Settings → Vehicle)"
                    ObdStatus.CONNECTING -> "OBD-II adapter: connecting…"
                    ObdStatus.CONNECTED -> "OBD-II adapter: connected"
                    ObdStatus.ERROR -> "OBD-II adapter: ${vehicle.obdMessage}"
                }
                Text(obdLine, color = if (vehicle.obdStatus == ObdStatus.ERROR) AlertRed else p.subtext, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoTile(Icons.Rounded.Speed, "Engine RPM", vehicle.rpm?.toString() ?: "--", Modifier.weight(1f))
                    InfoTile(Icons.Rounded.Thermostat, "Coolant", vehicle.coolantC?.let { "$it °C" } ?: "--", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoTile(Icons.Rounded.BatteryChargingFull, "12V battery", vehicle.voltage?.let { "%.1f V".format(it) } ?: "--", Modifier.weight(1f))
                    InfoTile(Icons.Rounded.Thermostat, "Outside", vehicle.outsideTempC?.let { "$it °C" } ?: "--", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InfoTile(Icons.Rounded.Straighten, "Trip distance", tripText(vehicle.tripKm, unit), Modifier.weight(1f))
                    InfoTile(Icons.Rounded.Timer, "Trip time", formatDuration(vehicle.tripSeconds), Modifier.weight(1f))
                }
                Text(
                    "Hybrid note: the Aqua's petrol engine switches off at low load, so 0 RPM is normal while driving in EV mode. " +
                        "Values shown as “--” are not provided by the car or adapter.",
                    color = p.subtext, fontSize = 12.sp
                )
                androidx.compose.material3.OutlinedButton(onClick = onResetTrip) { Text("Reset trip") }
            }
        }
    }
}

fun tripText(km: Float, unit: String): String =
    if (unit == "MPH") "%.1f mi".format(km * KMH_TO_MPH) else "%.1f km".format(km)
