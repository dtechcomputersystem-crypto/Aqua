package com.aquadrive.launcher.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.aquadrive.launcher.R
import com.aquadrive.launcher.ui.theme.LocalPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Hero image of the Toyota Aqua NHP10 Blue Edition. Uses the bundled picture unless the user
 * picked their own in Settings. Edges fade into the panel and a faint light sweep crosses the car.
 */
@Composable
fun VehicleDisplay(imageUri: String?, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val ctx = LocalContext.current

    val custom by produceState<ImageBitmap?>(initialValue = null, imageUri) {
        value = if (imageUri == null) null else withContext(Dispatchers.IO) {
            try {
                ctx.contentResolver.openInputStream(Uri.parse(imageUri))?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, BitmapFactory.Options().apply { inSampleSize = 2 })
                }?.asImageBitmap()
            } catch (_: Exception) {
                null // permission lost or file removed -> fall back to the bundled image
            }
        }
    }

    val transition = rememberInfiniteTransition(label = "sweep")
    val sweep by transition.animateFloat(
        initialValue = -0.3f, targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(6500, easing = LinearEasing), RepeatMode.Restart),
        label = "sweepX"
    )

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(2f)
                .drawWithContent {
                    drawContent()
                    // light sweep
                    val x = size.width * sweep
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, p.accent2.copy(alpha = 0.10f), Color.Transparent),
                            start = Offset(x - size.width * 0.15f, 0f),
                            end = Offset(x + size.width * 0.15f, size.height * 0.4f)
                        )
                    )
                    // fade edges into the panel colour
                    val edge = p.panel
                    drawRect(Brush.horizontalGradient(0f to edge, 0.12f to Color.Transparent, 0.88f to Color.Transparent, 1f to edge))
                    drawRect(Brush.verticalGradient(0f to edge, 0.14f to Color.Transparent, 0.86f to Color.Transparent, 1f to edge))
                }
        ) {
            val bmp = custom
            if (bmp != null) {
                Image(bmp, "Vehicle", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Image(
                    painterResource(R.drawable.aqua_nhp10_blue), "Toyota Aqua NHP10 Blue Edition",
                    Modifier.fillMaxSize(), contentScale = ContentScale.Crop
                )
            }
        }
    }
}
