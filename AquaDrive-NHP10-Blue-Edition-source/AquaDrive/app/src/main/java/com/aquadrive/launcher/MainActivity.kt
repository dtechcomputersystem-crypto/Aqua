package com.aquadrive.launcher

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.aquadrive.launcher.ui.AquaRoot
import com.aquadrive.launcher.ui.AquaViewModel
import com.aquadrive.launcher.ui.Screen
import com.aquadrive.launcher.ui.theme.AquaTheme
import kotlinx.coroutines.delay
import java.util.Calendar

class MainActivity : ComponentActivity() {

    private val vm: AquaViewModel by viewModels()

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            vm.onPermissionsChanged()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        hideSystemBars()
        requestRuntimePermissions()

        setContent {
            val settings by vm.settings.collectAsState()

            // AUTO mode: night between 18:00 and 06:00, re-evaluated every minute.
            val autoNight by produceState(initialValue = isNightNow()) {
                while (true) { value = isNightNow(); delay(60_000) }
            }
            val night = when (settings.themeMode) {
                "DAY" -> false
                "AUTO" -> autoNight
                else -> true
            }

            // Brightness + keep-screen-on follow the saved settings.
            LaunchedEffect(settings.brightness) {
                window.attributes = window.attributes.apply { screenBrightness = settings.brightness.coerceIn(0.1f, 1f) }
            }
            LaunchedEffect(settings.keepScreenOn) {
                if (settings.keepScreenOn) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }

            AquaTheme(night = night) { AquaRoot(vm) }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        vm.refreshMedia()
    }

    /** Pressing the Home button while the launcher is open returns to the dashboard. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) vm.navigate(Screen.Home)
    }

    private fun isNightNow(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour < 6 || hour >= 18
    }

    private fun hideSystemBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun requestRuntimePermissions() {
        val wanted = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= 31) wanted += Manifest.permission.BLUETOOTH_CONNECT
        permissionLauncher.launch(wanted.toTypedArray())
    }
}
