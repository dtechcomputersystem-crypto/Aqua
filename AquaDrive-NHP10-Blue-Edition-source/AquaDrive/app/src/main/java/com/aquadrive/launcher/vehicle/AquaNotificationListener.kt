package com.aquadrive.launcher.vehicle

import android.service.notification.NotificationListenerService

/**
 * Intentionally empty. Holding "Notification access" is what Android requires before an app may
 * read other apps' MediaSessions (track title, artwork, play state).
 */
class AquaNotificationListener : NotificationListenerService()
