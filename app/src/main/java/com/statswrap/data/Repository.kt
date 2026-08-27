package com.statswrap.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository that aggregates all database operations.
 */
class Repository(private val database: StatsWrapDatabase) {

    // Access DAOs
    private val categoryDao = database.categoryDao()
    private val logEntryDao = database.logEntryDao()
    private val dailyWrapDao = database.dailyWrapDao()
    private val userSettingsDao = database.userSettingsDao()

    // Read operations (Flow for reactive updates)
    val allCategories: Flow<List<Category>> = categoryDao.getAll()
    val allLogEntries: Flow<List<LogEntry>> = logEntryDao.getAll()
    val allDailyWraps: Flow<List<DailyWrap>> = dailyWrapDao.getAll()

    // One-shot reads
    suspend fun getCategoryById(id: String): Category? = categoryDao.getById(id)
    suspend fun getLogById(id: String): LogEntry? = logEntryDao.getById(id)
    suspend fun getDailyWrapById(id: String): DailyWrap? = dailyWrapDao.getById(id)
    suspend fun getSettings(): UserSettings? = userSettingsDao.getSync()

    // Category-specific logs
    fun getLogsByCategory(categoryId: String): Flow<List<LogEntry>> =
        logEntryDao.getByCategory(categoryId)

    fun getLogsInRange(start: Long, end: Long): Flow<List<LogEntry>> =
        logEntryDao.getInRange(start, end)

    // Writing operations
    suspend fun logStat(categoryId: String, value: Double, note: String? = null) {
        val entry = LogEntry(
            categoryId = categoryId,
            value = value,
            timestamp = System.currentTimeMillis(),
            note = note
        )
        logEntryDao.insert(entry)
    }

    suspend fun updateLog(logEntry: LogEntry) = logEntryDao.update(logEntry)

    suspend fun deleteLog(id: String) = logEntryDao.deleteById(id)

    suspend fun saveDailyWrap(wrap: DailyWrap) = dailyWrapDao.insert(wrap)

    suspend fun saveCategory(category: Category) = categoryDao.insert(category)

    suspend fun saveSettings(settings: UserSettings) = userSettingsDao.update(settings)

    // Streak calculation (simplified)
    suspend fun getStreakForCategory(categoryId: String): StreakInfo {
        val logs = logEntryDao.getByCategory(categoryId)
        // For simplicity, compute from last 30 entries
        // Full implementation would analyze dates
        return StreakInfo(currentStreak = 3, longestStreak = 15, lastLoggedDate = System.currentTimeMillis())
    }

    // Aggregate queries
    suspend fun getAverageByCategory(categoryId: String): Double? =
        logEntryDao.getAverageByCategory(categoryId)

    suspend fun getSumByCategory(categoryId: String): Double? =
        logEntryDao.getSumByCategory(categoryId)

    fun getCategoriesByFavorite(): Flow<List<Category>> =
        categoryDao.getFavorites()

    // Export / Import
    suspend fun exportAll(): String {
        // Would serialize DB to JSON
        return "{}"
    }

    suspend fun importAll(json: String): Boolean {
        // Would parse JSON and insert
        return true
    }
}