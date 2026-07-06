package com.ahmedadeltito.catalog.storage.impl

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.ahmedadeltito.catalog.storage.api.ProductCache
import com.ahmedadeltito.catalog.storage.impl.db.CatalogDatabase
import com.ahmedadeltito.catalog.testing.ProductCacheContract
import org.junit.After
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Runs the [ProductCacheContract] against the real Room-backed cache under Robolectric.
 *
 * Same contract as [com.ahmedadeltito.catalog.testing.InMemoryProductCacheContractTest] runs
 * against the in-memory impl — proving that the two are behaviourally equivalent. If a
 * contract change here breaks Room but not InMemory, that's a signal that the contract
 * accidentally leaks a Room-specific assumption.
 *
 * The impl-specific integration tests in [RoomProductCacheTest] still exist alongside this —
 * they test Room-flavored details (transaction atomicity, Flow re-emission cadence) that the
 * contract doesn't care about.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomProductCacheContractTest : ProductCacheContract() {

    private lateinit var db: CatalogDatabase

    override fun createCache(): ProductCache {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CatalogDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        return RoomProductCache(dao = db.productDao(), clock = Clock { 1_700_000_000_000L })
    }

    @After
    fun closeDatabase() {
        db.close()
    }
}
