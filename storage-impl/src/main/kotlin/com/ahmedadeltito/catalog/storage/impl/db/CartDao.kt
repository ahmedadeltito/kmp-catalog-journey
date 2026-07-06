package com.ahmedadeltito.catalog.storage.impl.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CartDao {

    @Query("SELECT * FROM cart ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<CartEntity>>

    @Query("SELECT * FROM cart")
    suspend fun snapshot(): List<CartEntity>

    @Query("SELECT * FROM cart WHERE productId = :id LIMIT 1")
    suspend fun findById(id: String): CartEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CartEntity)

    @Query("DELETE FROM cart WHERE productId = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM cart")
    suspend fun clear()

    /**
     * Increment the quantity for [id] by [delta], creating the row at [updatedAt] if it
     * doesn't exist. Deletes the row if the resulting quantity drops to <= 0. Runs in a
     * single transaction so concurrent taps on the +/- steppers don't race.
     */
    @Transaction
    suspend fun increment(id: String, delta: Int, updatedAt: Long) {
        val existing = findById(id)
        val next = (existing?.quantity ?: 0) + delta
        if (next <= 0) {
            deleteById(id)
        } else {
            upsert(CartEntity(productId = id, quantity = next, updatedAt = updatedAt))
        }
    }
}
