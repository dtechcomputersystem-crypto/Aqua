package com.aquadrive.launcher

import android.app.Application
import com.aquadrive.launcher.data.AppDatabase
import com.aquadrive.launcher.data.SettingsRepository
import com.aquadrive.launcher.vehicle.BluetoothManager
import com.aquadrive.launcher.vehicle.GPSManager
import com.aquadrive.launcher.vehicle.MediaRepository
import com.aquadrive.launcher.vehicle.OBDManager
import com.aquadrive.launcher.vehicle.WifiMonitor

/** Simple manual dependency container. */
class AquaApp : Application() {
    val database by lazy { AppDatabase.create(this) }
    val settingsRepository by lazy { SettingsRepository(database.settingsDao()) }
    val gps by lazy { GPSManager(this) }
    val bluetooth by lazy { BluetoothManager(this) }
    val obd by lazy { OBDManager(this) }
    val media by lazy { MediaRepository(this) }
    val wifi by lazy { WifiMonitor(this) }
}
