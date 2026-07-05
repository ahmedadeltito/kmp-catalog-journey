package com.ahmedadeltito.catalog.domain.model

/**
 * Typed identifier for a Product. Prevents accidentally passing a raw String from another domain
 * (e.g. a user id, an order id) where a product id is expected.
 *
 * Using a value class keeps the runtime cost identical to a raw String while giving us compile-time
 * safety and a clear place to hang parsing / validation as the app grows.
 */
@JvmInline
value class ProductId(val value: String) {
    init {
        require(value.isNotBlank()) { "ProductId cannot be blank" }
    }

    override fun toString(): String = value
}
