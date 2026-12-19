package com.aquadrive.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.aquadrive.launcher.ui.components.BottomBar
import com.aquadrive.launcher.ui.screens.AppsScreen
import com.aquadrive.launcher.ui.screens.DashboardScreen
import com.aquadrive.launcher.ui.screens.MusicScreen
import com.aquadrive.launcher.ui.screens.NavigationScreen
import com.aquadrive.launcher.ui.screens.PhoneScreen
import com.aquadrive.launcher.ui.screens.SettingsScreen
import com.aquadrive.launcher.ui.screens.SpeedometerScreen
import com.aquadrive.launcher.ui.theme.wallpaperBrush

/** Wallpaper + animated screen host + persistent bottom bar. */
@Composable
fun AquaRoot(vm: AquaViewModel) {
    val screen by vm.screen.collectAsState()
    val settings by vm.settings.collectAsState()
    val vehicle by vm.vehicle.collectAsState()
    val gps by vm.gps.collectAsState()
    val bt by vm.bluetooth.collectAsState()
    val wifi by vm.wifi.collectAsState()
    val media by vm.media.collectAsState()
    val resumeTick by vm.resumeTick.collectAsState()

    // Back always returns to the dashboard; on the dashboard itself it does nothing (this is the Home app).
    BackHandler { vm.navigate(Screen.Home) }

    Box(Modifier.fillMaxSize().background(wallpaperBrush(settings.wallpaper))) {
        Column(Modifier.fillMaxSize().padding(bottom = 8.dp)) {
            Box(Modifier.weight(1f)) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        (fadeIn() + slideInHorizontally { it / 12 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 12 })
                    },
                    label = "screens"
                ) { target ->
                    when (target) {
                        Screen.Home -> DashboardScreen(
                            settings, vehicle, gps, bt, wifi, media,
                            onNavigate = vm::navigate,
                            onPlayPause = vm::playPause, onNext = vm::next, onPrevious = vm::previous
                        )
                        Screen.Speedometer -> SpeedometerScreen(vehicle, settings, vm::resetTrip)
                        Screen.Navigation -> NavigationScreen(settings, gps) { dest ->
                            vm.updateSettings { it.copy(lastDestination = dest) }
                        }
                        Screen.Music -> MusicScreen(media, vm::playPause, vm::next, vm::previous)
                        Screen.Phone -> PhoneScreen(bt, onPermissionsChanged = vm::onPermissionsChanged)
                        Screen.Apps -> AppsScreen(resumeTick)
                        Screen.Settings -> SettingsScreen(
                            settings = settings,
                            resumeTick = resumeTick,
                            bondedDevices = vm::bondedDevices,
                            hasNotificationAccess = vm::hasNotificationAccess,
                            onChange = vm::updateSettings,
                            onResetTrip = vm::resetTrip
                        )
                    }
                }
            }
            BottomBar(
                current = screen, onSelect = vm::navigate,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }
    }
}
