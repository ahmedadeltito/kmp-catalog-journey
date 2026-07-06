package com.ahmedadeltito.catalog.testing

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.ProductCache
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

/**
 * Contract test for any [ProductCache] implementation.
 *
 * The whole architecture rests on the claim that a Room-backed cache and an in-memory cache
 * are behaviourally indistinguishable to the rest of the app. That claim only means something
 * if it's actually enforced — this test class is where it's enforced.
 *
 * ### How to use it
 *
 * Every impl (Room, SQLDelight, in-memory, future-Redis-cache-because-someone-had-an-idea)
 * writes a subclass:
 *
 * ```
 * class MyProductCacheContractTest : ProductCacheContract() {
 *     override fun createCache(): ProductCache = MyProductCache(...)
 * }
 * ```
 *
 * When we grow a new invariant ("upsert must be idempotent"), we add a single test here and
 * every subclass gains the new coverage automatically. When some impl silently drifts from
 * the contract, exactly one test fails and points at exactly one impl.
 *
 * ### What lives here vs. in impl-specific tests
 *
 * **Contract concerns** (this class): behavioural invariants callers rely on — return
 * values, ordering, emission semantics, mutation atomicity.
 *
 * **Impl-specific concerns** (subclass): timing of Room's Flow invalidations, transaction
 * boundaries, SQL error handling, schema migration. Not portable across impls, so not here.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class ProductCacheContract {

    /** Fresh cache per test. Subclasses control what "fresh" means for their storage layer. */
    protected abstract fun createCache(): ProductCache

    protected lateinit var cache: ProductCache
        private set

    @Before
    fun setUpContract() {
        cache = createCache()
    }

    // ---- snapshot -----------------------------------------------------------------------------

    @Test
    fun `snapshot is empty on a fresh cache`() = runTest {
        assertThat(cache.snapshot()).isEmpty()
    }

    @Test
    fun `snapshot reflects the last replaceAll`() = runTest {
        cache.replaceAll(listOf(alpha(), bravo()))

        val snapshot = cache.snapshot()
        assertThat(snapshot).hasSize(2)
        assertThat(snapshot.map { it.id.value }).containsExactly("p1", "p2")
    }

    // ---- observeProducts ----------------------------------------------------------------------

    @Test
    fun `observeProducts emits current then re-emits on mutation`() = runTest {
        cache.replaceAll(listOf(alpha()))

        cache.observeProducts().test {
            assertThat(awaitItem().map { it.id.value }).containsExactly("p1")

            cache.upsert(bravo())
            assertThat(awaitItem().map { it.id.value }).containsExactly("p1", "p2")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `replaceAll wipes previous rows atomically`() = runTest {
        cache.replaceAll(listOf(alpha(), bravo()))
        cache.replaceAll(listOf(charlie()))

        assertThat(cache.snapshot().map { it.id.value }).containsExactly("p3")
    }

    // ---- observeProduct -----------------------------------------------------------------------

    @Test
    fun `observeProduct emits null when the row is absent`() = runTest {
        cache.observeProduct(ProductId("nope")).test {
            assertThat(awaitItem()).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeProduct emits the row and updates on upsert`() = runTest {
        val id = ProductId("p1")

        cache.observeProduct(id).test {
            assertThat(awaitItem()).isNull()

            cache.upsert(alpha())
            assertThat(awaitItem()?.name).isEqualTo("Alpha")

            cache.upsert(alpha().copy(name = "Alpha v2"))
            assertThat(awaitItem()?.name).isEqualTo("Alpha v2")

            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- upsert -------------------------------------------------------------------------------

    @Test
    fun `upsert of the same product twice does not duplicate rows`() = runTest {
        cache.upsert(alpha())
        cache.upsert(alpha())

        assertThat(cache.snapshot()).hasSize(1)
    }

    @Test
    fun `upsert overwrites an existing row with the same id`() = runTest {
        cache.upsert(alpha())
        cache.upsert(alpha().copy(name = "Alpha v2"))

        assertThat(cache.snapshot().single().name).isEqualTo("Alpha v2")
    }

    // ---- clear --------------------------------------------------------------------------------

    @Test
    fun `clear removes every row`() = runTest {
        cache.replaceAll(listOf(alpha(), bravo(), charlie()))

        cache.clear()

        assertThat(cache.snapshot()).isEmpty()
    }

    // ---- test data ----------------------------------------------------------------------------

    private fun product(id: String, name: String): Product = Product(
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

    private fun alpha() = product("p1", "Alpha")
    private fun bravo() = product("p2", "Bravo")
    private fun charlie() = product("p3", "Charlie")
}
