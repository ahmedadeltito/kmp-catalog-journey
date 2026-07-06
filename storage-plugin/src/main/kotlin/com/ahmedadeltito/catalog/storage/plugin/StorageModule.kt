package com.ahmedadeltito.catalog.storage.plugin

import android.content.Context
import androidx.room.Room
import com.ahmedadeltito.catalog.storage.api.CartCache
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.ProductCache
import com.ahmedadeltito.catalog.storage.api.StorageComponent
import com.ahmedadeltito.catalog.storage.impl.Clock
import com.ahmedadeltito.catalog.storage.impl.RoomCartCache
import com.ahmedadeltito.catalog.storage.impl.RoomFavoriteCache
import com.ahmedadeltito.catalog.storage.impl.RoomProductCache
import com.ahmedadeltito.catalog.storage.impl.db.CartDao
import com.ahmedadeltito.catalog.storage.impl.db.CatalogDatabase
import com.ahmedadeltito.catalog.storage.impl.db.FavoriteDao
import com.ahmedadeltito.catalog.storage.impl.db.ProductDao
import dagger.Module
import dagger.Provides
import javax.inject.Singleton

/**
 * The Dagger `@Module` for the storage plugin. Moved out of `:storage-impl` in the Week 5
 * refactor so `:storage-impl` becomes a pure adapter module (no Dagger annotations).
 *
 * ### What changed vs. the Week 4 version
 *
 *   * Before: `@Binds` bound `RoomProductCache` (with `@Inject constructor` + `@Singleton`)
 *             to `ProductCache`. Same for favorites.
 *   * After: `@Provides` builds each cache manually — one `Clock` argument, one DAO argument,
 *            one `new RoomProductCache(...)` call. `:storage-impl` classes now have plain
 *            Kotlin constructors.
 *   * Added: `CartCache` binding + a `StorageComponent` provider that bundles all three
 *            caches into one component interface for downstream plugins to consume.
 *
 * `@Singleton` on the caches matches the Week 4 semantics — Room instances are heavyweight
 * (SQLite file handles) and we want one per process.
 */
@Module
object StorageModule {

    @Provides
    @Singleton
    fun provideDatabase(context: Context): CatalogDatabase =
        Room.databaseBuilder(
            context.applicationContext,
            CatalogDatabase::class.java,
            CatalogDatabase.NAME
        )
            // Week 5: v1 → v2 adds the `cart` table. Destructive fallback keeps dev builds
            // painless; a production app would ship a proper Migration(1, 2) that runs
            // `CREATE TABLE cart (...)` against the existing DB.
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideProductDao(db: CatalogDatabase): ProductDao = db.productDao()

    @Provides
    fun provideFavoriteDao(db: CatalogDatabase): FavoriteDao = db.favoriteDao()

    @Provides
    fun provideCartDao(db: CatalogDatabase): CartDao = db.cartDao()

    @Provides
    @Singleton
    fun provideClock(): Clock = Clock { System.currentTimeMillis() }

    @Provides
    @Singleton
    fun provideProductCache(dao: ProductDao, clock: Clock): ProductCache =
        RoomProductCache(dao = dao, clock = clock)

    @Provides
    @Singleton
    fun provideFavoriteCache(dao: FavoriteDao, clock: Clock): FavoriteCache =
        RoomFavoriteCache(dao = dao, clock = clock)

    @Provides
    @Singleton
    fun provideCartCache(dao: CartDao, clock: Clock): CartCache =
        RoomCartCache(dao = dao, clock = clock)

    @Provides
    @Singleton
    fun provideStorageComponent(
        productCache: ProductCache,
        favoriteCache: FavoriteCache,
        cartCache: CartCache
    ): StorageComponent = object : StorageComponent {
        override val productCache: ProductCache = productCache
        override val favoriteCache: FavoriteCache = favoriteCache
        override val cartCache: CartCache = cartCache
    }
}
