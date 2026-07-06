package com.ahmedadeltito.catalog.ui.list

import com.ahmedadeltito.catalog.domain.model.ProductId

/**
 * Every user-driven action the Product List screen can send back to the ViewModel.
 *
 * UDF rule: the screen never mutates state directly. It dispatches an intent, the ViewModel
 * decides how state should change, the screen re-renders.
 */
sealed interface ProductListUiIntent {

    data object Refresh : ProductListUiIntent

    data object Retry : ProductListUiIntent

    data class OpenProduct(val id: ProductId) : ProductListUiIntent

    /** Tapping the heart on a row. Fire-and-forget from the ViewModel's perspective. */
    data class ToggleFavorite(val id: ProductId) : ProductListUiIntent
}
