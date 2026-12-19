package com.aquadrive.launcher.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Single-row table holding every launcher setting. */
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    /** NIGHT, DAY or AUTO */
    val themeMode: String = "NIGHT",
    /** 0.1..1.0 window brightness */
    val brightness: Float = 0.85f,
    /** Index into Wallpapers */
    val wallpaper: Int = 0,
    /** KMH or MPH */
    val speedUnit: String = "KMH",
    /** null = bundled Aqua NHP10 Blue image, otherwise a content:// URI picked by the user */
    val vehicleImageUri: String? = null,
    val autoStart: Boolean = true,
    val keepScreenOn: Boolean = true,
    val obdEnabled: Boolean = false,
    /** BT or WIFI */
    val obdTransport: String = "BT",
    /** BT MAC address, or host:port for Wi-Fi adapters */
    val obdAddress: String = "",
    val obdDeviceName: String = "",
    val lastDestination: String = ""
)
