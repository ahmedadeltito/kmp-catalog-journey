package com.ahmedadeltito.catalog.domain.plugin

import app.cash.turbine.test
import com.ahmedadeltito.catalog.testing.FakeProductRepository
import com.ahmedadeltito.catalog.testing.SampleProducts
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The cross-feature adapter that exposes [com.ahmedadeltito.catalog.shared.ProductLookupPort]
 * on top of the catalog's own [com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort].
 *
 * These tests demonstrate what the doc §5.4 calls the cross-feature adapter contract:
 *   * The adapter emits ONLY the projection cart needs (id, name, priceCents, currency,
 *     imageUrl) — no category, no rating.
 *   * Missing ids surface as `null` values in the map, never dropped rows — orphaned cart
 *     lines survive the join.
 *   * The stream is fully reactive: the underlying `ProductRepositoryPort` emits, the
 *     adapter re-emits.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProductLookupAdapterTest {

    @Test
    fun `observeById returns the projection for a known product`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val adapter = ProductLookupAdapter(productRepository = repo)

        adapter.observeById(SampleProducts.Headphones.id.value).test {
            val info = awaitItem()
            assertThat(info).isNotNull()
            assertThat(info!!.name).isEqualTo(SampleProducts.Headphones.name)
            assertThat(info.priceCents).isEqualTo(SampleProducts.Headphones.priceCents.toInt())
            assertThat(info.currency).isEqualTo(SampleProducts.Headphones.currency)
            assertThat(info.imageUrl).isEqualTo(SampleProducts.Headphones.imageUrl)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeById returns null for an unknown product`() = runTest {
        val adapter = ProductLookupAdapter(
            productRepository = FakeProductRepository().withProducts(SampleProducts.All)
        )

        adapter.observeById("does-not-exist").test {
            assertThat(awaitItem()).isNull()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeByIds returns a map keyed by requested ids including nulls for missing`() =
        runTest {
            val adapter = ProductLookupAdapter(
                productRepository = FakeProductRepository().withProducts(SampleProducts.All)
            )

            val requested = listOf(
                SampleProducts.Headphones.id.value,
                "orphaned-id",
                SampleProducts.Keyboard.id.value
            )

            adapter.observeByIds(requested).test {
                val map = awaitItem()
                assertThat(map.keys).containsExactlyElementsIn(requested)
                assertThat(map[SampleProducts.Headphones.id.value]).isNotNull()
                assertThat(map[SampleProducts.Keyboard.id.value]).isNotNull()
                assertThat(map["orphaned-id"]).isNull()
                cancelAndIgnoreRemainingEvents()
            }
        }
}
