package com.ahmedadeltito.catalog.ui.cart

import com.ahmedadeltito.catalog.domain.model.ProductId

sealed interface CartNavEvent {

    /** Open the product's detail screen. */
    data class NavigateToDetail(val id: ProductId) : CartNavEvent

    /** Show the "order placed" confirmation. Mock in this course — no real checkout. */
    data object CheckoutConfirmed : CartNavEvent
}
