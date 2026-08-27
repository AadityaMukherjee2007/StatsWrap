package com.statswrap.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 1")
    fun get(): Flow<UserSettings>

    @Query("SELECT * FROM user_settings WHERE id = 1")
    suspend fun getSync(): UserSettings?

    @Update
    suspend fun update(settings: UserSettings)

    @Query("INSERT OR REPLACE INTO user_settings (id, reminderTime, theme, notificationsEnabled, cloudSyncEnabled, firstLaunch, lastReminderSent) VALUES (1, :reminderTime, :theme, :notificationsEnabled, :cloudSyncEnabled, :firstLaunch, :lastReminderSent)")
    suspend fun upsert(
        reminderTime: String,
        theme: String,
        notificationsEnabled: Boolean,
        cloudSyncEnabled: Boolean,
        firstLaunch: Boolean,
        lastReminderSent: Long
    )
}