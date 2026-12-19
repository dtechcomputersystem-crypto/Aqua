# Room / Kotlin are handled by consumer rules. Keep the notification listener (instantiated by the system).
-keep class com.aquadrive.launcher.vehicle.AquaNotificationListener { *; }
-keep class com.aquadrive.launcher.BootReceiver { *; }
