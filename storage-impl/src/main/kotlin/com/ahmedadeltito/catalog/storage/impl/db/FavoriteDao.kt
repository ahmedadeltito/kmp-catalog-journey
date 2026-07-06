package com.ahmedadeltito.catalog.storage.impl.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    @Query("SELECT * FROM favorites ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites WHERE productId = :id LIMIT 1")
    fun observeById(id: String): Flow<FavoriteEntity?>

    @Query("SELECT * FROM favorites WHERE syncState = 'Pending'")
    fun observePending(): Flow<List<FavoriteEntity>>

    @Query("SELECT * FROM favorites")
    suspend fun snapshot(): List<FavoriteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE productId = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE favorites SET syncState = :state, updatedAt = :updatedAt WHERE productId = :id")
    suspend fun setState(id: String, state: String, updatedAt: Long)

    @Query("DELETE FROM favorites")
    suspend fun clear()
}
