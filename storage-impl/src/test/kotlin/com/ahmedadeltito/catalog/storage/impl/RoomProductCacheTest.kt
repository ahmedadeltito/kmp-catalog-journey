package com.ahmedadeltito.catalog.storage.impl

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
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
 * Wide-boundary integration test for [RoomProductCache].
 *
 * We deliberately test the cache against a real (in-memory) Room DB rather than mocking the
 * DAO. Room's generated code is where the interesting stuff happens — the mapping, the Flow
 * plumbing, the transaction semantics. Robolectric gives us a JVM-side Android runtime so we
 * don't need instrumented tests to exercise it.
 *
 * The [Clock] is deterministic so `cachedAt` assertions are stable.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RoomProductCacheTest {

    private lateinit var db: CatalogDatabase
    private lateinit var cache: RoomProductCache

    private val fixedClock = Clock { 1_700_000_000_000L }

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            CatalogDatabase::class.java
        )
            .allowMainThreadQueries()
            .build()
        cache = RoomProductCache(dao = db.productDao(), clock = fixedClock)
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
    fun `replaceAll writes rows and observeProducts emits them`() = runTest {
        val products = listOf(product("p1", "Alpha"), product("p2", "Bravo"))

        cache.replaceAll(products)

        assertThat(cache.snapshot()).hasSize(2)
        cache.observeProducts().test {
            assertThat(awaitItem().map { it.id.value }).containsExactly("p1", "p2")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeProducts re-emits when a mutation occurs`() = runTest {
        cache.replaceAll(listOf(product("p1", "Alpha")))

        cache.observeProducts().test {
            assertThat(awaitItem()).hasSize(1)

            cache.upsert(product("p2", "Bravo"))

            assertThat(awaitItem()).hasSize(2)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `replaceAll wipes previous rows atomically`() = runTest {
        cache.replaceAll(listOf(product("p1", "Alpha"), product("p2", "Bravo")))
        cache.replaceAll(listOf(product("p3", "Charlie")))

        val snapshot = cache.snapshot()
        assertThat(snapshot).hasSize(1)
        assertThat(snapshot.single().id.value).isEqualTo("p3")
    }

    @Test
    fun `observeProduct emits null when the product is missing`() = runTest {
        cache.observeProduct(ProductId("does-not-exist")).test {
            assertThat(awaitItem()).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeProduct emits the row and updates on upsert`() = runTest {
        val id = ProductId("p1")
        cache.observeProduct(id).test {
            assertThat(awaitItem()).isNull()

            cache.upsert(product("p1", "Alpha"))
            assertThat(awaitItem()?.name).isEqualTo("Alpha")

            cache.upsert(product("p1", "Alpha v2"))
            assertThat(awaitItem()?.name).isEqualTo("Alpha v2")

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `clear removes all rows`() = runTest {
        cache.replaceAll(listOf(product("p1", "Alpha")))
        cache.clear()

        assertThat(cache.snapshot()).isEmpty()
    }

    private fun product(id: String, name: String) = Product(
        id = ProductId(id),
        name = name,
        description = "$name description",
        priceCents = 999,
        currency = "USD",
        imageUrl = null,
        inStock = true,
        rating = 4.5,
        category = "test",
        stockCount = 10
    )
}
