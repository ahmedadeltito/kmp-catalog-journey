package com.ahmedadeltito.catalog.storage.impl

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.impl.db.CatalogDatabase
import com.ahmedadeltito.catalog.testing.FavoriteCacheContract
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs the [FavoriteCacheContract] against the Room-backed cache under Robolectric. Twin of
 * [RoomProductCacheContractTest] — every impl-specific integration test in
 * [RoomFavoriteCacheTest] is still where it was; this class adds contract enforcement on top.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomFavoriteCacheContractTest : FavoriteCacheContract() {

    private lateinit var db: CatalogDatabase

    override fun createCache(): FavoriteCache {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CatalogDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        return RoomFavoriteCache(dao = db.favoriteDao(), clock = Clock { 1_700_000_000_000L })
    }

    @After
    fun closeDatabase() {
        db.close()
    }
}
