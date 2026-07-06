package com.ahmedadeltito.catalog.ui.cart

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.shared.ProductDisplayInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Hand-rolled fake for [CartRepositoryPort]. Every mutation updates the observable snapshot
 * so tests can `Turbine.test { }` the state transitions the ViewModel produces.
 *
 * The `products` map is what the fake uses to build each [CartRow.product] projection —
 * tests seed it with the display info they want to render.
 */
class FakeCartRepository(
    private val products: Map<ProductId, ProductDisplayInfo> = emptyMap()
) : CartRepositoryPort {

    private val quantities = MutableStateFlow<Map<ProductId, Int>>(emptyMap())

    var clearCallCount: Int = 0
        private set

    fun seedQuantity(id: ProductId, quantity: Int): FakeCartRepository = apply {
        quantities.update { current -> current + (id to quantity) }
    }

    override fun observeCart(): Flow<CartSnapshot> =
        kotlinx.coroutines.flow.combine(
            quantities,
            kotlinx.coroutines.flow.flowOf(products)
        ) { qs, ps -> buildSnapshot(qs, ps) }

    override suspend fun addToCart(productId: ProductId, delta: Int) {
        quantities.update { current ->
            val next = (current[productId] ?: 0) + delta
            if (next <= 0) current - productId else current + (productId to next)
        }
    }

    override suspend fun setQuantity(productId: ProductId, quantity: Int) {
        quantities.update { current ->
            if (quantity <= 0) current - productId else current + (productId to quantity)
        }
    }

    override suspend fun remove(productId: ProductId) {
        quantities.update { current -> current - productId }
    }

    override suspend fun clear() {
        clearCallCount++
        quantities.value = emptyMap()
    }

    private fun buildSnapshot(
        quantities: Map<ProductId, Int>,
        products: Map<ProductId, ProductDisplayInfo>
    ): CartSnapshot {
        val rows = quantities.entries.map { (id, qty) ->
            val product = products[id]
            val line = product?.let { it.priceCents.toLong() * qty } ?: 0L
            CartRow(productId = id, quantity = qty, product = product, lineTotalCents = line)
        }
        return CartSnapshot(
            rows = rows,
            totalCents = rows.sumOf { it.lineTotalCents },
            totalItemCount = rows.sumOf { it.quantity },
            currency = rows.firstNotNullOfOrNull { it.product?.currency }
        )
    }
}
