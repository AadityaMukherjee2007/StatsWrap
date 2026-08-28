package com.statswrap.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.statswrap.data.Repository
import com.statswrap.data.StatsWrapDatabase
import com.statswrap.data.UserSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Re-schedules the daily reminder after the device reboots, because Android
 * wipes all scheduled alarms on shutdown. We also re-create notification
 * channels since they live in NotificationManager and survive reboot, but
 * re-creating is cheap and idempotent.
 */
class BootReceiver : BroadcastReceiver() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != "android.intent.action.QUICKBOOT_POWERON" &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }

        // Re-create channels (idempotent) in case they were reset.
        NotificationChannels.createAll(context)

        // Re-schedule the alarm only if the user has notifications enabled.
        scope.launch {
            try {
                val db = StatsWrapDatabase.getInstance(context.applicationContext)
                val repository = Repository(db)
                val settings: UserSettings = repository.getSettings() ?: UserSettings()
                if (settings.notificationsEnabled) {
                    ReminderScheduler.schedule(context, settings.reminderTime)
                    Log.i("BootReceiver", "Re-scheduled reminder after $action")
                }
            } catch (t: Throwable) {
                // Never crash a broadcast receiver — the OS will silently swallow
                // and the next reminder would just never fire.
                Log.e("BootReceiver", "Failed to re-schedule reminder", t)
            }
        }
    }
}
