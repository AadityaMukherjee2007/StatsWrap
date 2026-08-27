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
}