package com.statswrap.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import java.util.Calendar

/**
 * Schedules / cancels the daily reminder alarm.
 *
 * Uses AlarmManager.setInexactRepeating so we do not need the SCHEDULE_EXACT_ALARM
 * / USE_EXACT_ALARM runtime permission. A few minutes of drift per day is fine
 * for a "remind me to log my stats" prompt.
 */
object ReminderScheduler {

    private const val TAG = "ReminderScheduler"

    /** Internal request code for the daily alarm PendingIntent. */
    private const val REQUEST_CODE_DAILY = 1001

    /**
     * Schedule the daily reminder at the given [time] ("HH:mm").
     * If the time today has already passed, the first fire is tomorrow at that time.
     */
    fun schedule(context: Context, time: String) {
        val (hour, minute) = parseTime(time) ?: run {
            Log.w(TAG, "schedule: invalid time '$time', aborting")
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)

        // First trigger: next occurrence of hour:minute.
        val triggerAt = nextTriggerMillis(hour, minute)

        // Cancel anything previously scheduled so we never end up with two
        // daily reminders if the user toggled on/off multiple times.
        alarmManager.cancel(pendingIntent)

        // setInexactRepeating is allowed without the SCHEDULE_EXACT_ALARM permission.
        // INTERVAL_DAY (86_400_000 ms) — the OS treats this as a daily cadence.
        val interval = AlarmManager.INTERVAL_DAY
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            interval,
            pendingIntent
        )
        Log.i(TAG, "Scheduled daily reminder at $hour:${"%02d".format(minute)} (first fire at $triggerAt)")
    }

    /** Cancel any previously scheduled daily reminder. */
    fun cancel(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        Log.i(TAG, "Cancelled daily reminder")
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_DAILY_REMINDER
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(context, REQUEST_CODE_DAILY, intent, flags)
    }

    private fun parseTime(time: String): Pair<Int, Int>? {
        val parts = time.split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    private fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= now.timeInMillis) {
            // Already past today's occurrence — push to tomorrow.
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }
}
