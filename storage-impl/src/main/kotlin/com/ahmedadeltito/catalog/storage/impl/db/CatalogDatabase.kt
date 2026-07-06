package com.ahmedadeltito.catalog.storage.impl.db

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * The single Room database for the app. Two tables — products and favorites — both cached
 * on-device for offline-first browsing.
 *
 * Schema version 1 is the Week 4 baseline. Week 6's KMP migration replaces the whole
 * Room-based module with SQLDelight; migrations across storage engines are out of scope.
 */
@Database(
    entities = [ProductEntity::class, FavoriteEntity::class],
    version = 1,
    exportSchema = true
)
abstract class CatalogDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun favoriteDao(): FavoriteDao

    companion object {
        const val NAME = "catalog.db"
    }
}
