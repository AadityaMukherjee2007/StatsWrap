package com.statswrap.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [Category::class, LogEntry::class, DailyWrap::class, UserSettings::class],
    version = 2,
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

        /**
         * v1 → v2: introduce a `source` column on log_entries so future
         * importers can distinguish manual logs from integration logs
         * (wearables, quick-tile, etc.). Defaults to 'manual' for any
         * existing row, keeping the data layout fully backwards-compatible.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "ALTER TABLE log_entries ADD COLUMN source TEXT NOT NULL DEFAULT 'manual'"
                )
            }
        }

        fun getInstance(context: Context): StatsWrapDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context).also { INSTANCE = it }
            }

        private fun build(context: Context): StatsWrapDatabase {
            val appContext = context.applicationContext
            // Single IO scope used by the onCreate seed. A SupervisorJob means
            // one failed insert does not cancel siblings; a fresh scope per
            // build() call keeps it scoped to this database lifetime.
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

            // We build the RoomDatabase inside an `also` block so the callback
            // can close over the constructed instance directly. This avoids
            // re-entering getInstance() from inside the seed (which would
            // synchronize on a still-null INSTANCE and effectively re-build).
            lateinit var database: StatsWrapDatabase

            database = Room.databaseBuilder(
                appContext,
                StatsWrapDatabase::class.java,
                "statswrap.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        // onCreate() only fires on the very first creation of
                        // the database file, so the seed is naturally
                        // idempotent across app launches. It does NOT fire on
                        // upgrades (e.g. v1 → v2) — those run MIGRATION_*.
                        // We still guard the individual inserts with
                        // OnConflictStrategy.IGNORE (see CategoryDao) so a
                        // partially-populated DB (e.g. a previous failed
                        // seed) cannot blow up.
                        scope.launch {
                            val categoryDao = database.categoryDao()
                            for (category in Category.defaults) {
                                categoryDao.insert(category)
                            }
                            // Initialize default settings row.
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
                .addMigrations(MIGRATION_1_2)
                .build()

            return database
        }
    }
}