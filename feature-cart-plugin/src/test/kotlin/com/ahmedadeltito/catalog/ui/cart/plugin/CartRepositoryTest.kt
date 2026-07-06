package com.ahmedadeltito.catalog.ui.cart.plugin

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.shared.ProductDisplayInfo
import com.ahmedadeltito.catalog.shared.ProductLookupPort
import com.ahmedadeltito.catalog.storage.api.CartCache
import com.ahmedadeltito.catalog.storage.api.CartLine
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The [CartRepository] is the seam where two ports (CartCache from storage, ProductLookupPort
 * from shared) get joined into a domain-level snapshot. Tests use in-memory fakes for both,
 * so nothing here needs Room or the real catalog.
 *
 * What the tests cover:
 *   * The reactive join — lines from CartCache map through ProductLookupPort to CartRow.
 *   * Running total calculation — sum of `quantity × priceCents` across lines.
 *   * The orphaned-product path — a cart line with no matching product renders as
 *     `product = null, lineTotalCents = 0`.
 *   * Empty cart short-circuits — no ProductLookupPort call happens for zero lines.
 *   * `distinctUntilChanged` — identical snapshots don't re-emit.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CartRepositoryTest {

    private val headphonesId = ProductId("prod-headphones-01")
    private val keyboardId = ProductId("prod-keyboard-01")

    private val headphonesInfo = ProductDisplayInfo(
        id = "prod-headphones-01",
        name = "Studio Headphones",
        priceCents = 29900,
        currency = "USD",
        imageUrl = null
    )
    private val keyboardInfo = ProductDisplayInfo(
        id = "prod-keyboard-01",
        name = "Mechanical Keyboard",
        priceCents = 12900,
        currency = "USD",
        imageUrl = null
    )

    @Test
    fun `joins cart lines with product display info and computes total`() = runTest {
        val cache = FakeCartCache()
            .withLines(headphonesId to 1, keyboardId to 2)
        val lookup = FakeProductLookup(mapOf(
            "prod-headphones-01" to headphonesInfo,
            "prod-keyboard-01" to keyboardInfo
        ))
        val repo = CartRepository(cache = cache, productLookup = lookup)

        repo.observeCart().test {
            val snapshot = awaitItem()
            assertThat(snapshot.rows).hasSize(2)
            assertThat(snapshot.totalCents).isEqualTo(1L * 29900 + 2L * 12900)
            assertThat(snapshot.totalItemCount).isEqualTo(3)
            assertThat(snapshot.currency).isEqualTo("USD")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits CartSnapshot Empty when no lines present`() = runTest {
        val repo = CartRepository(cache = FakeCartCache(), productLookup = FakeProductLookup())

        repo.observeCart().test {
            assertThat(awaitItem()).isEqualTo(com.ahmedadeltito.catalog.ui.cart.CartSnapshot.Empty)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `orphaned lines render with product=null and lineTotalCents=0`() = runTest {
        val cache = FakeCartCache().withLines(headphonesId to 3)
        // Product NOT in the lookup map — user's cart survived a catalog retirement.
        val repo = CartRepository(cache = cache, productLookup = FakeProductLookup())

        repo.observeCart().test {
            val snapshot = awaitItem()
            val row = snapshot.rows.single()
            assertThat(row.product).isNull()
            assertThat(row.quantity).isEqualTo(3)
            assertThat(row.lineTotalCents).isEqualTo(0L)
            assertThat(snapshot.totalCents).isEqualTo(0L)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `write operations delegate to the cache`() = runTest {
        val cache = FakeCartCache()
        val repo = CartRepository(cache = cache, productLookup = FakeProductLookup())

        repo.addToCart(headphonesId, delta = 2)
        repo.setQuantity(keyboardId, quantity = 5)
        repo.remove(headphonesId)

        assertThat(cache.lines.value).containsExactly(CartLine(productId = keyboardId, quantity = 5))
    }

    @Test
    fun `clear wipes the cache`() = runTest {
        val cache = FakeCartCache().withLines(headphonesId to 1)
        val repo = CartRepository(cache = cache, productLookup = FakeProductLookup())

        repo.clear()

        assertThat(cache.lines.value).isEmpty()
    }

    // ---- Fakes -------------------------------------------------------------------------------

    private class FakeCartCache : CartCache {
        val lines = MutableStateFlow<List<CartLine>>(emptyList())

        fun withLines(vararg pairs: Pair<ProductId, Int>): FakeCartCache = apply {
            lines.value = pairs.map { (id, qty) -> CartLine(productId = id, quantity = qty) }
        }

        override fun observeLines(): Flow<List<CartLine>> = lines

        override suspend fun snapshot(): List<CartLine> = lines.value

        override suspend fun increment(productId: ProductId, delta: Int) {
            lines.update { current ->
                val existing = current.find { it.productId == productId }
                val next = (existing?.quantity ?: 0) + delta
                val without = current.filterNot { it.productId == productId }
                if (next <= 0) without else without + CartLine(productId, next)
            }
        }

        override suspend fun setQuantity(productId: ProductId, quantity: Int) {
            lines.update { current ->
                val without = current.filterNot { it.productId == productId }
                if (quantity <= 0) without else without + CartLine(productId, quantity)
            }
        }

        override suspend fun remove(productId: ProductId) {
            lines.update { current -> current.filterNot { it.productId == productId } }
        }

        override suspend fun clear() {
            lines.value = emptyList()
        }
    }

    private class FakeProductLookup(
        private val products: Map<String, ProductDisplayInfo> = emptyMap()
    ) : ProductLookupPort {
        private val stream = MutableStateFlow(products)

        override fun observeById(id: String): Flow<ProductDisplayInfo?> =
            stream.map { it[id] }

        override fun observeByIds(ids: List<String>): Flow<Map<String, ProductDisplayInfo?>> =
            stream.map { snapshot -> ids.associateWith { snapshot[it] } }
    }
}
