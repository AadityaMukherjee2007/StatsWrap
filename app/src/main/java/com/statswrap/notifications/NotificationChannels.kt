package com.statswrap.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/**
 * Channel IDs and the single source of truth for creating channels.
 *
 * Channel creation is idempotent — repeated calls with the same id + name
 * are no-ops, so it is safe to call [createAll] from multiple places.
 */
object NotificationChannels {
    const val DAILY_REMINDERS = "daily_reminders"

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val daily = NotificationChannel(
            DAILY_REMINDERS,
            "Daily reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle nudges to log your stats."
            enableLights(true)
            enableVibration(true)
        }
        manager.createNotificationChannel(daily)
    }
}
