package com.statswrap.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [Category::class, LogEntry::class, DailyWrap::class, UserSettings::class],
    version = 1,
    exportSchema = false
)
abstract class StatsWrapDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun logEntryDao(): LogEntryDao
    abstract fun dailyWrapDao(): DailyWrapDao
    abstract fun userSettingsDao(): UserSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: StatsWrapDatabase? = null

        fun getInstance(context: Context): StatsWrapDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context).also { INSTANCE = it }
            }

        private fun build(context: Context): StatsWrapDatabase {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                context.applicationContext,
                StatsWrapDatabase::class.java,
                "statswrap.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // Pre-populate default categories
                        scope.launch {
                            val database = getInstance(context)
                            database.categoryDao().let { dao ->
                                Category.defaults.forEach { category ->
                                    dao.insert(category)
                                }
                            }
                            // Initialize default settings
                            database.userSettingsDao().upsert(
                                reminderTime = "09:00",
                                theme = "system",
                                notificationsEnabled = true,
                                cloudSyncEnabled = false,
                                firstLaunch = true,
                                lastReminderSent = 0
                            )
                        }
                    }
                })
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}