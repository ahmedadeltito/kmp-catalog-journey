package com.ahmedadeltito.catalog.ui.cart

import com.ahmedadeltito.catalog.domain.model.ProductId

sealed interface CartUiIntent {

    /** Bump the quantity of a line by ±1. Deletes the line when quantity would drop to 0. */
    data class ChangeQuantity(val id: ProductId, val delta: Int) : CartUiIntent

    /** Explicitly remove a line, regardless of current quantity. */
    data class Remove(val id: ProductId) : CartUiIntent

    /** Open the product's detail screen. */
    data class OpenProduct(val id: ProductId) : CartUiIntent

    /** Wipe the cart — mock "checkout" for the course. */
    data object Checkout : CartUiIntent
}
