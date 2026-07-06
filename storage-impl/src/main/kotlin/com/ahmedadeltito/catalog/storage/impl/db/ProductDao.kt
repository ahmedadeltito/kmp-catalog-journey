package com.ahmedadeltito.catalog.storage.impl.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Products DAO. Room generates the implementation at compile time via KSP.
 *
 * Key observations for the offline-first pattern:
 *   * `observeAll()` and `observeById()` return `Flow` — Room re-emits automatically on any
 *     mutation to the `products` table. That's the mechanism that makes the whole
 *     "network writes cache, cache pushes to UI" story work with zero manual plumbing.
 *   * `replaceAll` is `@Transaction` — the observers see either the old list or the entire
 *     new list, never a partially-updated intermediate.
 */
@Dao
interface ProductDao {

    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ProductEntity?>

    @Query("SELECT * FROM products ORDER BY name ASC")
    suspend fun snapshot(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(product: ProductEntity)

    @Query("DELETE FROM products")
    suspend fun clear()

    /**
     * Full-catalog refresh: wipe + reinsert as a single transaction so observers never see
     * an empty intermediate state. Used by the repository after a successful `refreshProducts()`.
     */
    @Transaction
    suspend fun replaceAll(products: List<ProductEntity>) {
        clear()
        upsertAll(products)
    }
}
