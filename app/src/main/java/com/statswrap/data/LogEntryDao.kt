package com.statswrap.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LogEntryDao {
    @Insert
    suspend fun insert(logEntry: LogEntry): Long

    @Insert
    suspend fun insertAll(logEntries: List<LogEntry>)

    @Update
    suspend fun update(logEntry: LogEntry)

    @Delete
    suspend fun delete(logEntry: LogEntry)

    @Query("SELECT * FROM log_entries ORDER BY timestamp DESC")
    fun getAll(): Flow<List<LogEntry>>

    @Query("SELECT * FROM log_entries WHERE categoryId = :categoryId ORDER BY timestamp DESC")
    fun getByCategory(categoryId: String): Flow<List<LogEntry>>

    @Query("SELECT * FROM log_entries WHERE timestamp BETWEEN :start AND :end ORDER BY timestamp DESC")
    fun getInRange(start: Long, end: Long): Flow<List<LogEntry>>

    @Query("SELECT * FROM log_entries WHERE id = :id")
    fun getById(id: String): LogEntry?

    @Query("DELETE FROM log_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT AVG(value) FROM log_entries WHERE categoryId = :categoryId")
    fun getAverageByCategory(categoryId: String): Double?

    @Query("SELECT MAX(value) FROM log_entries WHERE categoryId = :categoryId")
    fun getMaxByCategory(categoryId: String): Double?

    @Query("SELECT MIN(value) FROM log_entries WHERE categoryId = :categoryId")
    fun getMinByCategory(categoryId: String): Double?

    @Query("SELECT SUM(value) FROM log_entries WHERE categoryId = :categoryId")
    fun getSumByCategory(categoryId: String): Double?

    // ── New in v2 ──────────────────────────────────────────────────────

    /**
     * Most recent entry for a category, or null if the category has
     * never been logged. Uses the composite (categoryId, timestamp)
     * index — single-row LIMIT 1 seek.
     */
    @Query("SELECT * FROM log_entries WHERE categoryId = :categoryId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestForCategory(categoryId: String): LogEntry?

    /**
     * Number of entries whose timestamp falls in [start, end].
     * Cheap COUNT(*) that hits the timestamp index.
     */
    @Query("SELECT COUNT(*) FROM log_entries WHERE timestamp BETWEEN :start AND :end")
    suspend fun countInRange(start: Long, end: Long): Int

    /**
     * Returns rows shaped for grouping: each row is
     * (startOfDayLocal, count) computed in SQL via integer division
     * on the timestamp. Room returns the column as a String key (we
     * parse it back to Long in the Repository). The composite index on
     * timestamp is enough — no separate covering index required.
     */
    @Query(
        """
        SELECT (timestamp - :offsetMillis) / 86400000 AS dayBucket,
               COUNT(*) AS dayCount
        FROM log_entries
        WHERE timestamp BETWEEN :start AND :end
        GROUP BY dayBucket
        ORDER BY dayBucket ASC
        """
    )
    fun getDailyCountsRaw(start: Long, end: Long, offsetMillis: Long): Flow<List<DailyCountRow>>
}

/**
 * Plain data holder for the daily-count query. The SQL alias
 * `dayBucket` resolves to a column Room exposes as `dayBucket` on
 * this row. SQLite returns integers as Long.
 */
data class DailyCountRow(
    val dayBucket: Long,
    val dayCount: Int
)