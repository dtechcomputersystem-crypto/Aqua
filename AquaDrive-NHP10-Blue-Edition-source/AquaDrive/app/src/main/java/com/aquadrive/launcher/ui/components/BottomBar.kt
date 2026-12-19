package com.aquadrive.launcher.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.aquadrive.launcher.ui.Screen

private data class NavItem(val screen: Screen, val icon: ImageVector, val label: String)

private val items = listOf(
    NavItem(Screen.Home, Icons.Rounded.Home, "Home"),
    NavItem(Screen.Navigation, Icons.Rounded.Navigation, "Navigation"),
    NavItem(Screen.Music, Icons.Rounded.MusicNote, "Music"),
    NavItem(Screen.Phone, Icons.Rounded.Phone, "Phone"),
    NavItem(Screen.Apps, Icons.Rounded.Apps, "Apps"),
    NavItem(Screen.Settings, Icons.Rounded.Settings, "Settings")
)

@Composable
fun BottomBar(current: Screen, onSelect: (Screen) -> Unit, modifier: Modifier = Modifier) {
    Panel(modifier.fillMaxWidth().height(68.dp), corner = 18.dp) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items.forEach { item ->
                TouchButton(
                    icon = item.icon,
                    label = item.label,
                    selected = current == item.screen ||
                        (item.screen == Screen.Home && current == Screen.Speedometer),
                    onClick = { onSelect(item.screen) },
                    modifier = Modifier.weight(1f).height(56.dp)
                )
            }
        }
    }
}
