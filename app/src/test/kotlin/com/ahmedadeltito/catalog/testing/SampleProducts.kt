package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId

/**
 * Deterministic test data. Every test that needs a Product should build one from here rather than
 * inline — makes intent clearer ("we're testing the *empty* case", not "look at these five random
 * fields I typed in").
 */
object SampleProducts {

    val Headphones = Product(
        id = ProductId("prod-headphones-01"),
        name = "Studio Headphones",
        description = "Over-ear reference monitors.",
        priceCents = 29900,
        currency = "USD",
        imageUrl = "https://example.com/img/headphones.jpg",
        inStock = true
    )

    val Keyboard = Product(
        id = ProductId("prod-keyboard-01"),
        name = "Mechanical Keyboard",
        description = "Tactile switches, hot-swap sockets.",
        priceCents = 12900,
        currency = "USD",
        imageUrl = "https://example.com/img/keyboard.jpg",
        inStock = true
    )

    val Mouse = Product(
        id = ProductId("prod-mouse-01"),
        name = "Wireless Mouse",
        description = "Low-latency USB-C dongle.",
        priceCents = 4500,
        currency = "USD",
        imageUrl = null,
        inStock = false
    )

    val All: List<Product> = listOf(Headphones, Keyboard, Mouse)
}
