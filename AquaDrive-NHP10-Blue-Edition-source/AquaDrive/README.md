# Aqua Drive – NHP10 Blue Edition

Android car-launcher for the Toyota Aqua NHP10 (2011–2021), Kotlin + Jetpack Compose + Material 3, MVVM, Room, Coroutines/Flow.
Package: `com.aquadrive.launcher` · minSdk 24 · targetSdk 34 · landscape only (1024×600 and 1280×720 head units).

> **Build status:** the source was written without access to the Android SDK, so it has **not been compiled yet**.
> Expect to fix a few small compile errors on first build, if any.

## Get the APK

### Option A – Android Studio (recommended)
1. Install Android Studio (Ladybug or newer) – it downloads the SDK and Gradle for you.
2. *File → Open* → select this folder, wait for Gradle sync.
3. *Build → Build Bundle(s) / APK(s) → Build APK(s)*.
4. APK: `app/build/outputs/apk/debug/app-debug.apk`

### Option B – command line
```
./gradlew assembleDebug        # needs JDK 17 and ANDROID_HOME pointing at an Android SDK (platform 35)
```

### Option C – no local setup (GitHub)
Push this folder to a GitHub repository. The workflow in `.github/workflows/build-apk.yml` builds the APK;
download it from *Actions → latest run → Artifacts → AquaDrive-debug-apk*.

## Install on the head unit
Copy the APK to a USB stick / use `adb install app-debug.apk`, allow "unknown sources", then open **Aqua Drive**.
On first launch accept Location and Bluetooth permissions. Then in **Settings**:
* *Set as default launcher* → choose Aqua Drive → *Always*.
* *Allow boot start* (display over other apps) if you do not use it as the default launcher.
* *Notification access* → enable Aqua Drive (needed for track title / artwork).
* *Vehicle data* → enable OBD, pick your paired ELM327 (Bluetooth) or enter `192.168.0.10:35000` (Wi-Fi).

## Data honesty
Nothing is simulated. Speed comes from the OBD adapter if connected and answering, otherwise from GPS, otherwise it shows `--`.
RPM, coolant, 12 V voltage and outside temperature only appear when the ELM327 returns real values (standard Mode 01 PIDs 0C, 05, 42, 46, 0D).
The Aqua is a hybrid: 0 RPM is normal while the petrol engine is off.

## Project layout
```
app/src/main/java/com/aquadrive/launcher/
  MainActivity.kt, AquaApp.kt, BootReceiver.kt
  data/      SettingsEntity, SettingsDao (+AppDatabase), SettingsRepository       (Room)
  vehicle/   GPSManager, BluetoothManager, OBDManager, MediaRepository, WifiMonitor, AquaNotificationListener
  ui/        AquaViewModel, AquaRoot
  ui/theme/  Theme.kt (night/day palettes, wallpapers)
  ui/components/ Components.kt (glow border, panel, buttons), VehicleDisplay.kt, BottomBar.kt
  ui/screens/ Dashboard, Speedometer, Music, Navigation, Phone, Apps, Settings
```

## Known limits
* Android Auto: the button launches the Android Auto app if installed; projection itself is handled by that app and the head unit.
* Navigation: Maps/Waze are launched with a destination; their live route cannot be read back.
* Trip counter lives in memory (resets when the app process is killed).
* Release build is signed with the debug key for convenience – use your own keystore to distribute.
