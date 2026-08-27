package com.statswrap.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyWrapDao {
    @Insert
    suspend fun insert(dailyWrap: DailyWrap)

    @Insert
    suspend fun insertAll(dailyWraps: List<DailyWrap>)

    @Update
    suspend fun update(dailyWrap: DailyWrap)

    @Delete
    suspend fun delete(dailyWrap: DailyWrap)

    @Query("SELECT * FROM daily_wraps ORDER BY periodStart DESC")
    fun getAll(): Flow<List<DailyWrap>>

    @Query("SELECT * FROM daily_wraps WHERE categoryId = :categoryId ORDER BY periodStart DESC")
    fun getByCategory(categoryId: String): Flow<List<DailyWrap>>

    @Query("SELECT * FROM daily_wraps WHERE periodStart BETWEEN :start AND :end ORDER BY periodStart DESC")
    fun getInRange(start: Long, end: Long): Flow<List<DailyWrap>>

    @Query("SELECT * FROM daily_wraps WHERE id = :id")
    fun getById(id: String): DailyWrap?

    @Query("DELETE FROM daily_wraps WHERE id = :id")
    suspend fun deleteById(id: String)
}