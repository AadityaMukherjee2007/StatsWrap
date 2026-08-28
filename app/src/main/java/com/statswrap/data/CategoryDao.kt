package com.statswrap.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    // IGNORE (not REPLACE) so a re-seed of the same id does not blow away
    // user customizations (isFavorite, sortOrder) on a category that already
    // exists in the DB. The seed callback only fires on first DB creation,
    // but this also makes a manual re-seed call from the UI safe.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: Category)

    @Update
    suspend fun update(category: Category)

    @Delete
    suspend fun delete(category: Category)

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC")
    fun getAll(): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE id = :id")
    fun getById(id: String): Category?

    @Query("SELECT * FROM categories WHERE isFavorite = true ORDER BY sortOrder ASC")
    fun getFavorites(): Flow<List<Category>>
}