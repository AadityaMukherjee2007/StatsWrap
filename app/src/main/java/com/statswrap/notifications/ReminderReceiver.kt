package com.statswrap.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.statswrap.MainActivity
import com.statswrap.R

/**
 * Receives the daily-reminder alarm and posts a notification.
 *
 * Notification channel "daily_reminders" is created eagerly in
 * [com.statswrap.premium.StatsWrapApp.onCreate] for API 26+.
 */
class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_DAILY_REMINDER) return

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        // Tap intent: opens MainActivity.
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val tapPending = PendingIntent.getActivity(context, 0, tapIntent, tapFlags)

        val notification = NotificationCompat.Builder(context, NotificationChannels.DAILY_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("Time to log your stats")
            .setContentText("Take a second to record today. Future-you will thank present-you.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Take a second to record today. Future-you will thank present-you.")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        notificationManager.notify(NOTIFICATION_ID_DAILY, notification)
    }

    companion object {
        const val ACTION_DAILY_REMINDER = "com.statswrap.action.DAILY_REMINDER"
        private const val NOTIFICATION_ID_DAILY = 4242
    }
}
