package com.ahmedadeltito.catalog.storage.impl

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.SyncState
import com.ahmedadeltito.catalog.storage.impl.db.CatalogDatabase
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Wide-boundary tests for [RoomFavoriteCache]. Same reasoning as [RoomProductCacheTest]: we
 * exercise the real DAO on an in-memory database. The `SyncState` tracking is critical for
 * the optimistic-write / rollback story, so it gets its own test cases here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomFavoriteCacheTest {

    private lateinit var db: CatalogDatabase
    private lateinit var cache: RoomFavoriteCache

    private val fixedClock = Clock { 1_700_000_000_000L }

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CatalogDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        cache = RoomFavoriteCache(dao = db.favoriteDao(), clock = fixedClock)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `snapshot is empty on a fresh cache`() = runTest {
        assertThat(cache.snapshot()).isEmpty()
    }

    @Test
    fun `add stores a favorite as Pending by default and observeFavorites includes it`() = runTest {
        val id = ProductId("p1")
        cache.add(id, SyncState.Pending)

        assertThat(cache.snapshot()).containsExactly(id)
        cache.observeFavorites().test {
            assertThat(awaitItem()).containsExactly(id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeIsFavorite reflects add and remove transitions`() = runTest {
        val id = ProductId("p1")

        cache.observeIsFavorite(id).test {
            assertThat(awaitItem()).isFalse()

            cache.add(id, SyncState.Pending)
            assertThat(awaitItem()).isTrue()

            cache.remove(id)
            assertThat(awaitItem()).isFalse()

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observePending reports only unsynced favorites`() = runTest {
        val pending = ProductId("p1")
        val synced = ProductId("p2")

        cache.add(pending, SyncState.Pending)
        cache.add(synced, SyncState.Synced)

        cache.observePending().test {
            assertThat(awaitItem()).containsExactly(pending)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `markSynced moves a favorite out of the pending set`() = runTest {
        val id = ProductId("p1")
        cache.add(id, SyncState.Pending)

        cache.observePending().test {
            assertThat(awaitItem()).containsExactly(id)

            cache.markSynced(id)

            assertThat(awaitItem()).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clear removes all favorites`() = runTest {
        cache.add(ProductId("p1"), SyncState.Pending)
        cache.add(ProductId("p2"), SyncState.Synced)

        cache.clear()

        assertThat(cache.snapshot()).isEmpty()
    }
}
