package com.aquadrive.launcher.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aquadrive.launcher.ui.theme.LocalPalette
import com.aquadrive.launcher.ui.theme.uiScale

/** Animated neon border: three soft halos plus a crisp 1.5dp line. */
fun Modifier.glowBorder(color: Color, corner: Dp = 20.dp, intensity: Float = 1f): Modifier = composed {
    val transition = rememberInfiniteTransition(label = "glow")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    drawBehind {
        val r = CornerRadius(corner.toPx())
        for (i in 3 downTo 1) {
            drawRoundRect(
                color = color.copy(alpha = (0.07f * (4 - i) * pulse * intensity).coerceIn(0f, 1f)),
                cornerRadius = r,
                style = Stroke(width = (i * 3).dp.toPx())
            )
        }
        drawRoundRect(
            color = color.copy(alpha = (0.85f * pulse * intensity).coerceIn(0f, 1f)),
            cornerRadius = r,
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    corner: Dp = 20.dp,
    glow: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val p = LocalPalette.current
    Box(
        modifier = modifier
            .then(if (glow) Modifier.glowBorder(p.accent, corner) else Modifier.border(1.dp, p.accent.copy(alpha = 0.3f), RoundedCornerShape(corner)))
            .clip(RoundedCornerShape(corner))
            .background(Brush.verticalGradient(listOf(p.panelHi.copy(alpha = 0.92f), p.panel.copy(alpha = 0.96f)))),
        content = content
    )
}

/** Large touch target (min 56dp) with an icon and optional label. */
@Composable
fun TouchButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    selected: Boolean = false,
    size: Dp = 56.dp,
    tint: Color? = null
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(16.dp)
    val color = tint ?: if (selected) p.accent2 else p.text
    Column(
        modifier = modifier
            .defaultMinSize(minWidth = size, minHeight = size)
            .clip(shape)
            .background(if (selected) p.accent.copy(alpha = 0.22f) else p.accent.copy(alpha = 0.08f))
            .border(1.dp, if (selected) p.accent2 else p.accent.copy(alpha = 0.35f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(size * 0.5f))
        if (label != null) {
            Text(label, color = color, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Small labelled value tile used for trip / voltage / temperature info. */
@Composable
fun InfoTile(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null
) {
    val p = LocalPalette.current
    val s = uiScale()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(p.accent.copy(alpha = 0.08f))
            .border(1.dp, p.accent.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = p.accent2, modifier = Modifier.size((22 * s).dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, color = p.subtext, fontSize = (11 * s).sp, maxLines = 1)
            Text(
                value, color = valueColor ?: p.text, fontSize = (17 * s).sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    val p = LocalPalette.current
    Text(
        text.uppercase(), color = p.accent2, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
    )
}

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))

// ---- helpers --------------------------------------------------------------------------------

fun Context.isInstalled(pkg: String): Boolean = try {
    packageManager.getPackageInfo(pkg, 0); true
} catch (_: Exception) {
    false
}

fun Context.launchPackage(pkg: String): Boolean {
    val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try { startActivity(intent); true } catch (_: Exception) { false }
}

fun Context.openUri(uri: String, pkg: String? = null): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (pkg != null && isInstalled(pkg)) intent.setPackage(pkg)
    return try { startActivity(intent); true } catch (_: Exception) { false }
}

fun formatDuration(totalSeconds: Long): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

const val PKG_MAPS = "com.google.android.apps.maps"
const val PKG_WAZE = "com.waze"
const val PKG_ANDROID_AUTO = "com.google.android.projection.gearhead"
