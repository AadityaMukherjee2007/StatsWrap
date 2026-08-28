package com.statswrap.data

import androidx.room.DatabaseConfiguration
import androidx.room.InvalidationTracker
import androidx.sqlite.db.SupportSQLiteOpenHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking

/**
 * In-memory fake DAOs. We can't drive Room from a plain JVM unit test
 * without Robolectric, and we don't want to add that dependency for a
 * focused set of pure-data tests. The Repository logic under test does
 * not care that the DAOs come from SQLite, so a hand-rolled in-memory
 * implementation is sufficient.
 *
 * All four DAOs share a [FakeDaoBus] `tick` flow so Flow-based queries
 * re-emit when any DAO mutates — close enough to Room's invalidation
 * tracker for the assertions we need.
 */
internal object FakeDaoBus {
    private val _tick = MutableStateFlow(0)
    val tick: Flow<Int> = _tick.asStateFlow()
    fun bump() {
        _tick.value = _tick.value + 1
    }
}

internal class FakeCategoryDao : CategoryDao {
    val items: MutableList<Category> = mutableListOf()

    override suspend fun insert(category: Category) {
        // Mirror OnConflictStrategy.IGNORE behaviour from the real DAO.
        if (items.none { it.id == category.id }) {
            items.add(category)
            FakeDaoBus.bump()
        }
    }

    override suspend fun update(category: Category) {
        val idx = items.indexOfFirst { it.id == category.id }
        if (idx >= 0) {
            items[idx] = category
            FakeDaoBus.bump()
        }
    }

    override suspend fun delete(category: Category) {
        if (items.removeAll { it.id == category.id }) {
            FakeDaoBus.bump()
        }
    }

    override fun getAll(): Flow<List<Category>> =
        FakeDaoBus.tick.map { items.sortedBy { it.sortOrder } }

    override fun getById(id: String): Category? = items.firstOrNull { it.id == id }

    override fun getFavorites(): Flow<List<Category>> =
        FakeDaoBus.tick.map {
            items.filter { it.isFavorite }.sortedBy { it.sortOrder }
        }
}

internal class FakeLogEntryDao : LogEntryDao {
    val items: MutableList<LogEntry> = mutableListOf()

    override suspend fun insert(logEntry: LogEntry): Long {
        items.add(logEntry)
        FakeDaoBus.bump()
        return items.size.toLong()
    }

    override suspend fun insertAll(logEntries: List<LogEntry>) {
        items.addAll(logEntries)
        FakeDaoBus.bump()
    }

    override suspend fun update(logEntry: LogEntry) {
        val idx = items.indexOfFirst { it.id == logEntry.id }
        if (idx >= 0) {
            items[idx] = logEntry
            FakeDaoBus.bump()
        }
    }

    override suspend fun delete(logEntry: LogEntry) {
        if (items.removeAll { it.id == logEntry.id }) {
            FakeDaoBus.bump()
        }
    }

    override fun getAll(): Flow<List<LogEntry>> =
        FakeDaoBus.tick.map { items.sortedByDescending { it.timestamp } }

    override fun getByCategory(categoryId: String): Flow<List<LogEntry>> =
        FakeDaoBus.tick.map {
            items.filter { it.categoryId == categoryId }.sortedByDescending { it.timestamp }
        }

    override fun getInRange(start: Long, end: Long): Flow<List<LogEntry>> =
        FakeDaoBus.tick.map {
            items.filter { it.timestamp in start..end }.sortedByDescending { it.timestamp }
        }

    override fun getById(id: String): LogEntry? = items.firstOrNull { it.id == id }

    override suspend fun deleteById(id: String) {
        if (items.removeAll { it.id == id }) {
            FakeDaoBus.bump()
        }
    }

    override fun getAverageByCategory(categoryId: String): Double? =
        items.filter { it.categoryId == categoryId }
            .takeIf { it.isNotEmpty() }
            ?.map { it.value }
            ?.average()

    override fun getMaxByCategory(categoryId: String): Double? =
        items.filter { it.categoryId == categoryId }
            .maxOfOrNull { it.value }

    override fun getMinByCategory(categoryId: String): Double? =
        items.filter { it.categoryId == categoryId }
            .minOfOrNull { it.value }

    override fun getSumByCategory(categoryId: String): Double? =
        items.filter { it.categoryId == categoryId }
            .takeIf { it.isNotEmpty() }
            ?.sumOf { it.value }

    override suspend fun getLatestForCategory(categoryId: String): LogEntry? =
        items.filter { it.categoryId == categoryId }
            .maxByOrNull { it.timestamp }

    override suspend fun countInRange(start: Long, end: Long): Int =
        items.count { it.timestamp in start..end }

    override fun getDailyCountsRaw(
        start: Long,
        end: Long,
        offsetMillis: Long
    ): Flow<List<DailyCountRow>> =
        FakeDaoBus.tick.map {
            items
                .filter { it.timestamp in start..end }
                .groupBy { (it.timestamp - offsetMillis) / 86_400_000L }
                .map { (bucket, list) -> DailyCountRow(bucket, list.size) }
                .sortedBy { it.dayBucket }
        }
}

internal class FakeDailyWrapDao : DailyWrapDao {
    val items: MutableList<DailyWrap> = mutableListOf()

    override suspend fun insert(dailyWrap: DailyWrap) {
        items.add(dailyWrap)
        FakeDaoBus.bump()
    }

    override suspend fun insertAll(dailyWraps: List<DailyWrap>) {
        items.addAll(dailyWraps)
        FakeDaoBus.bump()
    }

    override suspend fun update(dailyWrap: DailyWrap) {
        val idx = items.indexOfFirst { it.id == dailyWrap.id }
        if (idx >= 0) {
            items[idx] = dailyWrap
            FakeDaoBus.bump()
        }
    }

    override suspend fun delete(dailyWrap: DailyWrap) {
        if (items.removeAll { it.id == dailyWrap.id }) {
            FakeDaoBus.bump()
        }
    }

    override fun getAll(): Flow<List<DailyWrap>> =
        FakeDaoBus.tick.map { items.sortedByDescending { it.periodStart } }

    override fun getByCategory(categoryId: String): Flow<List<DailyWrap>> =
        FakeDaoBus.tick.map {
            items.filter { it.categoryId == categoryId }.sortedByDescending { it.periodStart }
        }

    override fun getInRange(start: Long, end: Long): Flow<List<DailyWrap>> =
        FakeDaoBus.tick.map {
            items.filter { it.periodStart in start..end }.sortedByDescending { it.periodStart }
        }

    override fun getById(id: String): DailyWrap? = items.firstOrNull { it.id == id }

    override suspend fun deleteById(id: String) {
        if (items.removeAll { it.id == id }) {
            FakeDaoBus.bump()
        }
    }
}

internal class FakeUserSettingsDao : UserSettingsDao {
    var current: UserSettings = UserSettings()

    override fun get(): Flow<UserSettings> = FakeDaoBus.tick.map { current }

    override suspend fun getSync(): UserSettings? = current

    override suspend fun update(settings: UserSettings) {
        current = settings
        FakeDaoBus.bump()
    }

    override suspend fun upsert(
        reminderTime: String,
        theme: String,
        notificationsEnabled: Boolean,
        cloudSyncEnabled: Boolean,
        firstLaunch: Boolean,
        lastReminderSent: Long
    ) {
        current = UserSettings(
            id = 1,
            reminderTime = reminderTime,
            theme = theme,
            notificationsEnabled = notificationsEnabled,
            cloudSyncEnabled = cloudSyncEnabled,
            firstLaunch = firstLaunch,
            lastReminderSent = lastReminderSent
        )
        FakeDaoBus.bump()
    }
}

/**
 * Concrete subclass of [StatsWrapDatabase] that hands out the shared
 * in-memory fakes. The abstract methods are the only ones we need to
 * implement — Room is never asked to build or open a real database
 * because we never call `getInstance()` from a test.
 */
internal class FakeStatsWrapDatabase : StatsWrapDatabase() {
    val fakeCategoryDao: FakeCategoryDao = FakeCategoryDao()
    val fakeLogEntryDao: FakeLogEntryDao = FakeLogEntryDao()
    val fakeDailyWrapDao: FakeDailyWrapDao = FakeDailyWrapDao()
    val fakeUserSettingsDao: FakeUserSettingsDao = FakeUserSettingsDao()

    override fun categoryDao(): CategoryDao = fakeCategoryDao
    override fun logEntryDao(): LogEntryDao = fakeLogEntryDao
    override fun dailyWrapDao(): DailyWrapDao = fakeDailyWrapDao
    override fun userSettingsDao(): UserSettingsDao = fakeUserSettingsDao

    override fun clearAllTables() {
        fakeCategoryDao.items.clear()
        fakeLogEntryDao.items.clear()
        fakeDailyWrapDao.items.clear()
        fakeUserSettingsDao.current = UserSettings()
        FakeDaoBus.bump()
    }

    override fun createInvalidationTracker(): InvalidationTracker =
        InvalidationTracker(this)

    override fun createOpenHelper(config: DatabaseConfiguration): SupportSQLiteOpenHelper =
        throw UnsupportedOperationException(
            "FakeStatsWrapDatabase never opens a real SQLite database — only used for Repository unit tests."
        )
}

/**
 * Synchronously read the first value of a `Flow<List<T>>` and return it.
 * Used in tests where we want the current snapshot of a fake DAO's
 * flow without spinning up a coroutine. `MutableStateFlow.first()`
 * returns the current value immediately, which is exactly what we
 * want — no need to subscribe to a hot flow indefinitely.
 */
internal fun <T> Flow<List<T>>.firstOrEmpty(): List<T> = runBlocking { first() }
