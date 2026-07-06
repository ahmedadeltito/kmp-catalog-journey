package com.ahmedadeltito.catalog.storage.impl.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The single Room database for the app. Three tables — products, favorites, and cart.
 *
 * Schema history:
 *   * **v1 (Week 4)** — products + favorites tables. Cache-first browsing + optimistic
 *     favorites with sync state.
 *   * **v2 (Week 5)** — adds the cart table. Cart lines are `productId + quantity + updatedAt`;
 *     the display fields come from the products table via the cross-feature lookup port.
 *
 * Migrations across storage engines (Room → SQLDelight in Week 6) are out of scope.
 * Between v1 and v2 we let `fallbackToDestructiveMigration()` handle the schema change —
 * a real app would supply a proper `Migration(1, 2)` here, but for this course a dev-time
 * reset is easier to reason about.
 */
@Database(
    entities = [ProductEntity::class, FavoriteEntity::class, CartEntity::class],
    version = 2,
    exportSchema = true
)
abstract class CatalogDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun cartDao(): CartDao

    companion object {
        const val NAME = "catalog.db"
    }
}
