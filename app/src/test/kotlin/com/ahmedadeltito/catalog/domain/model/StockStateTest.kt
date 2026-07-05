package com.ahmedadeltito.catalog.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class StockStateTest {

    private val base = Product(
        id = ProductId("p1"),
        name = "Widget",
        description = "",
        priceCents = 1000,
        currency = "USD",
        imageUrl = null,
        inStock = true,
        rating = 4.0,
        category = "misc",
        stockCount = null
    )

    // ---- from(Product) — the factory that drives the pattern -----------------------------------

    @Test
    fun `null stockCount and inStock=true is InStock`() {
        val product = base.copy(stockCount = null, inStock = true)
        assertThat(StockState.from(product)).isEqualTo(StockState.InStock)
    }

    @Test
    fun `null stockCount and inStock=false is OutOfStock`() {
        val product = base.copy(stockCount = null, inStock = false)
        assertThat(StockState.from(product)).isEqualTo(StockState.OutOfStock)
    }

    @Test
    fun `stockCount 0 is OutOfStock regardless of inStock flag`() {
        assertThat(StockState.from(base.copy(stockCount = 0, inStock = true)))
            .isEqualTo(StockState.OutOfStock)
        assertThat(StockState.from(base.copy(stockCount = 0, inStock = false)))
            .isEqualTo(StockState.OutOfStock)
    }

    @Test
    fun `stockCount within LowStock threshold returns LowStock with that remaining`() {
        for (count in 1..StockState.LOW_STOCK_THRESHOLD) {
            val product = base.copy(stockCount = count)
            val state = StockState.from(product)
            assertThat(state).isEqualTo(StockState.LowStock(remaining = count))
        }
    }

    @Test
    fun `stockCount above threshold is InStock`() {
        val product = base.copy(stockCount = StockState.LOW_STOCK_THRESHOLD + 1)
        assertThat(StockState.from(product)).isEqualTo(StockState.InStock)
    }

    // ---- LowStock invariant ---------------------------------------------------------------------

    @Test
    fun `LowStock cannot be constructed with zero or negative remaining`() {
        assertThrows(IllegalArgumentException::class.java) { StockState.LowStock(remaining = 0) }
        assertThrows(IllegalArgumentException::class.java) { StockState.LowStock(remaining = -1) }
    }
}
