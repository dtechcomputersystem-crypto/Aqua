package com.aquadrive.launcher.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aquadrive.launcher.AquaApp
import com.aquadrive.launcher.data.SettingsEntity
import com.aquadrive.launcher.vehicle.BtState
import com.aquadrive.launcher.vehicle.GpsState
import com.aquadrive.launcher.vehicle.MediaState
import com.aquadrive.launcher.vehicle.ObdState
import com.aquadrive.launcher.vehicle.ObdStatus
import com.aquadrive.launcher.vehicle.WifiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Screen { Home, Speedometer, Navigation, Music, Phone, Apps, Settings }

enum class SpeedSource { OBD, GPS, NONE }

/** Everything the dashboard shows about the car. Null = unavailable (rendered as "--"). */
data class VehicleState(
    val speedKmh: Float? = null,
    val speedSource: SpeedSource = SpeedSource.NONE,
    val rpm: Int? = null,
    val coolantC: Int? = null,
    val voltage: Float? = null,
    val outsideTempC: Int? = null,
    val obdStatus: ObdStatus = ObdStatus.OFF,
    val obdMessage: String = "",
    val tripKm: Float = 0f,
    val tripSeconds: Long = 0L
)

private data class Trip(val km: Float = 0f, val seconds: Long = 0L)

@OptIn(ExperimentalCoroutinesApi::class)
class AquaViewModel(app: Application) : AndroidViewModel(app) {

    private val container = app as AquaApp

    val screen = MutableStateFlow(Screen.Home)
    /** Bumped when permissions change: restarts the GPS / Bluetooth / OBD streams. */
    private val refreshTick = MutableStateFlow(0)
    /** Bumped on every resume: lets screens (Apps grid, Settings) reload cheap data. */
    private val resumeCounter = MutableStateFlow(0)
    val resumeTick: StateFlow<Int> = resumeCounter

    val settings: StateFlow<SettingsEntity> = container.settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, SettingsEntity())

    val gps: StateFlow<GpsState> = refreshTick
        .flatMapLatest { container.gps.updates() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, GpsState())

    val bluetooth: StateFlow<BtState> = refreshTick
        .flatMapLatest { container.bluetooth.state() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, BtState())

    val wifi: StateFlow<WifiState> = container.wifi.state()
        .stateIn(viewModelScope, SharingStarted.Eagerly, WifiState())

    val media: StateFlow<MediaState> = container.media.state

    private val obd: StateFlow<ObdState> = combine(settings.map { Triple(it.obdEnabled, it.obdTransport, it.obdAddress) }
        .distinctUntilChanged(), refreshTick) { cfg, _ -> cfg }
        .flatMapLatest { (enabled, transport, address) ->
            if (!enabled || address.isBlank()) flowOf(ObdState())
            else container.obd.stream(transport, address)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, ObdState())

    private val trip = MutableStateFlow(Trip())

    val vehicle: StateFlow<VehicleState> = combine(gps, obd, trip) { g, o, t ->
        val obdLive = o.status == ObdStatus.CONNECTED && o.speedKmh != null
        val speed: Float?
        val source: SpeedSource
        when {
            obdLive -> { speed = o.speedKmh!!.toFloat(); source = SpeedSource.OBD }
            g.fix && g.speedKmh != null -> { speed = g.speedKmh; source = SpeedSource.GPS }
            else -> { speed = null; source = SpeedSource.NONE }
        }
        VehicleState(
            speedKmh = speed,
            speedSource = source,
            rpm = o.rpm,
            coolantC = o.coolantC,
            voltage = o.voltage,
            outsideTempC = o.ambientC,
            obdStatus = o.status,
            obdMessage = o.message,
            tripKm = t.km,
            tripSeconds = t.seconds
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, VehicleState())

    init {
        // Trip counter: distance is integrated from the measured speed once per second.
        viewModelScope.launch {
            while (true) {
                delay(1000)
                val s = vehicle.value.speedKmh
                trip.update { Trip(km = it.km + if (s != null && s >= 2f) s / 3600f else 0f, seconds = it.seconds + 1) }
            }
        }
        container.media.refresh()
    }

    // ---- actions ------------------------------------------------------------------------------

    fun navigate(to: Screen) { screen.value = to }

    /** Call from onResume and after any permission result. */
    fun onPermissionsChanged() {
        refreshTick.update { it + 1 }
        container.media.refresh()
    }

    /** Cheap: re-checks notification access / active media sessions (called on every resume). */
    fun refreshMedia() {
        container.media.refresh()
        resumeCounter.update { it + 1 }
    }

    fun resetTrip() { trip.value = Trip() }

    fun playPause() = container.media.playPause()
    fun next() = container.media.next()
    fun previous() = container.media.previous()

    fun bondedDevices() = container.bluetooth.bondedDevices()
    fun hasNotificationAccess() = container.media.hasNotificationAccess()

    fun updateSettings(transform: (SettingsEntity) -> SettingsEntity) {
        viewModelScope.launch { container.settingsRepository.update(transform) }
    }
}
