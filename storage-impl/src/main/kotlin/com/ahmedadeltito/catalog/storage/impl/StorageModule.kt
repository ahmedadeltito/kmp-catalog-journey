package com.ahmedadeltito.catalog.storage.impl

import android.content.Context
import androidx.room.Room
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.ProductCache
import com.ahmedadeltito.catalog.storage.impl.db.CatalogDatabase
import com.ahmedadeltito.catalog.storage.impl.db.FavoriteDao
import com.ahmedadeltito.catalog.storage.impl.db.ProductDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import javax.inject.Singleton

/**
 * Dagger wiring for the persistence layer.
 *
 * ### What this module contributes to the graph
 *   * `CatalogDatabase` — the single Room database instance, singleton-scoped so we don't
 *     open the SQLite file more than once.
 *   * `ProductDao` and `FavoriteDao` — extracted from the database. Any consumer that
 *     depends on a DAO gets it without needing to know about the database at all.
 *   * `ProductCache` and `FavoriteCache` bindings — the domain-shaped ports the rest of the
 *     app codes against. Neither :catalog-impl nor :feature-* ever imports Room.
 *   * `Clock` — a real `System.currentTimeMillis()` provider. Tests bind a fake.
 *
 * ### Per the Week 3B convention
 *
 * This module lives inside `:storage-impl` alongside the implementations it wires. Week 5's
 * `-plugin` refactor will move it into a sibling `:storage-plugin` so `:storage-impl` can
 * be swapped for a different persistence engine without touching the DI graph.
 */
@Module
abstract class StorageModule {

    @Binds
    @Singleton
    abstract fun bindProductCache(impl: RoomProductCache): ProductCache

    @Binds
    @Singleton
    abstract fun bindFavoriteCache(impl: RoomFavoriteCache): FavoriteCache

    companion object {
        @Provides
        @Singleton
        fun provideDatabase(context: Context): CatalogDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                CatalogDatabase::class.java,
                CatalogDatabase.NAME
            )
                // Week 4 baseline: no migrations yet. Destructive fallback keeps dev builds
                // painless if the schema evolves. Real apps ship proper migrations from v2
                // onwards.
                .fallbackToDestructiveMigration()
                .build()

        @Provides
        fun provideProductDao(db: CatalogDatabase): ProductDao = db.productDao()

        @Provides
        fun provideFavoriteDao(db: CatalogDatabase): FavoriteDao = db.favoriteDao()

        @Provides
        @Singleton
        fun provideClock(): Clock = Clock { System.currentTimeMillis() }
    }
}
