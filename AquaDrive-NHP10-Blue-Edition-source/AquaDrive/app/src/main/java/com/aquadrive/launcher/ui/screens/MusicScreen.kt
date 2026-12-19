package com.aquadrive.launcher.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aquadrive.launcher.ui.components.Panel
import com.aquadrive.launcher.ui.components.TouchButton
import com.aquadrive.launcher.ui.theme.LocalPalette
import com.aquadrive.launcher.vehicle.MediaState

@Composable
fun MusicScreen(media: MediaState, onPlayPause: () -> Unit, onNext: () -> Unit, onPrevious: () -> Unit) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        // Artwork
        Panel(Modifier.weight(1f).fillMaxHeight()) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.fillMaxHeight().aspectRatio(1f).clip(RoundedCornerShape(20.dp))
                        .background(p.accent.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    val art = media.art
                    if (art != null) Image(art.asImageBitmap(), "Album art", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    else Icon(Icons.Rounded.MusicNote, null, tint = p.accent2, modifier = Modifier.size(96.dp))
                }
            }
        }
        // Track + controls
        Panel(Modifier.weight(1.2f).fillMaxHeight()) {
            Column(
                Modifier.fillMaxSize().padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    media.title ?: if (media.hasAccess) "Nothing playing" else "Track info unavailable",
                    color = p.text, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    listOfNotNull(media.artist, media.album).joinToString("  ·  ").ifBlank { media.sourceApp ?: "" },
                    color = p.subtext, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                )
                if (media.sourceApp != null) {
                    Spacer(Modifier.height(4.dp))
                    Text("via ${media.sourceApp}", color = p.accent2, fontSize = 12.sp)
                }
                Spacer(Modifier.height(28.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
                    TouchButton(Icons.Rounded.SkipPrevious, onPrevious, size = 72.dp)
                    TouchButton(if (media.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, onPlayPause, size = 88.dp, selected = true)
                    TouchButton(Icons.Rounded.SkipNext, onNext, size = 72.dp)
                }
                if (!media.hasAccess) {
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "Play/Pause/Next/Previous still work through media keys. To show the track title and artwork, " +
                            "allow Aqua Drive under Notification access.",
                        color = p.subtext, fontSize = 13.sp, textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }) { Text("Grant notification access") }
                }
            }
        }
    }
}
