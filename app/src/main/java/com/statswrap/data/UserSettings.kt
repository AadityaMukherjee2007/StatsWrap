package com.statswrap.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Single-row settings entity (id is always 1).
 */
@Entity(tableName = "user_settings")
data class UserSettings(
    @PrimaryKey val id: Int = 1,
    val reminderTime: String = "09:00", // HH:mm format
    val theme: String = "system", // light, dark, system
    val notificationsEnabled: Boolean = true,
    val cloudSyncEnabled: Boolean = false,
    val firstLaunch: Boolean = true,
    val lastReminderSent: Long = 0
) {
    companion object {
        fun fromJson(json: String): UserSettings {
            // TODO: Implement
            return UserSettings()
        }

        fun toJson(settings: UserSettings): String {
            // TODO: Implement
            return "{}"
        }
    }
}