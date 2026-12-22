package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedColorDao {
    @Query("SELECT * FROM saved_colors ORDER BY createdAt DESC")
    fun getAllColors(): Flow<List<SavedColorEntity>>

    @Query("SELECT * FROM saved_colors WHERE id = :id LIMIT 1")
    fun getColorById(id: Long): Flow<SavedColorEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertColor(color: SavedColorEntity): Long

    @Query("DELETE FROM saved_colors WHERE id = :id")
    suspend fun deleteById(id: Long)
}
