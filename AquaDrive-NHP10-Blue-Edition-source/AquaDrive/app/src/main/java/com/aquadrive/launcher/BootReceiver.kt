package com.aquadrive.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Starts the dashboard when the head unit boots.
 *
 * Android 10+ blocks background activity starts. This works when:
 *  - Aqua Drive is the default Home launcher (the system starts Home itself), or
 *  - "Display over other apps" is granted (Settings -> Startup).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as AquaApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = app.settingsRepository.current().autoStart
                val canStart = android.os.Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(context)
                if (enabled && canStart) {
                    context.startActivity(
                        Intent(context, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    )
                }
            } finally {
                pending.finish()
            }
        }
    }
}
