package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.LiveCharacterConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceQueenDao {
    @Query("SELECT * FROM characters ORDER BY isFavorite DESC, isBuiltIn DESC, updatedAt DESC")
    fun observeAllCharacters(): Flow<List<LiveCharacterConfig>>

    @Query("SELECT * FROM characters WHERE id = :id LIMIT 1")
    suspend fun getCharacterById(id: String): LiveCharacterConfig?

    @Query("SELECT * FROM characters WHERE id = :id LIMIT 1")
    fun observeCharacterById(id: String): Flow<LiveCharacterConfig?>

    @Query("SELECT COUNT(*) FROM characters")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<LiveCharacterConfig>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(items: List<LiveCharacterConfig>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: LiveCharacterConfig)

    @Update
    suspend fun update(item: LiveCharacterConfig)

    @Query("UPDATE characters SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE characters SET isDownloaded = :downloaded WHERE packId = :packId")
    suspend fun setPackDownloaded(packId: String, downloaded: Boolean)

    @Query("DELETE FROM characters WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomById(id: String)
}
