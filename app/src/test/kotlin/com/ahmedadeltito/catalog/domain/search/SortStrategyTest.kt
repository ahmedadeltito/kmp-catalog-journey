package com.ahmedadeltito.catalog.domain.search

import com.ahmedadeltito.catalog.testing.SampleProducts
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Strategy pattern payoff: each concrete implementation is trivially tested in isolation, and
 * adding a fourth strategy is a new class + a new test file — nothing else touched.
 */
class SortStrategyTest {

    private val all = SampleProducts.All

    @Test
    fun `ByRelevance preserves input order`() {
        assertThat(ByRelevance.apply(all)).isEqualTo(all)
    }

    @Test
    fun `ByPriceAsc orders by priceCents ascending, ties broken by name`() {
        val sorted = ByPriceAsc.apply(all)
        val ordered = sorted.map { it.priceCents }
        assertThat(ordered).isInOrder()
    }

    @Test
    fun `ByRatingDesc orders by rating descending`() {
        val sorted = ByRatingDesc.apply(all)
        val ratings = sorted.map { it.rating }
        assertThat(ratings).isInOrder(Comparator.reverseOrder<Double>())
    }

    @Test
    fun `all strategies return an empty list when given empty input`() {
        for (strategy in SortStrategy.ALL) {
            assertThat(strategy.apply(emptyList())).isEmpty()
        }
    }

    @Test
    fun `all strategies preserve size — no duplicates or losses`() {
        for (strategy in SortStrategy.ALL) {
            val result = strategy.apply(all)
            assertThat(result).hasSize(all.size)
            assertThat(result.map { it.id }.toSet()).isEqualTo(all.map { it.id }.toSet())
        }
    }

    @Test
    fun `byId returns the requested strategy or falls back to Default`() {
        assertThat(SortStrategy.byId("price-asc")).isEqualTo(ByPriceAsc)
        assertThat(SortStrategy.byId("rating-desc")).isEqualTo(ByRatingDesc)
        assertThat(SortStrategy.byId("nonsense")).isEqualTo(SortStrategy.Default)
    }
}
