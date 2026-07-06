package com.ahmedadeltito.catalog.ui.favorites

import com.ahmedadeltito.catalog.domain.model.ProductId

sealed interface FavoritesUiIntent {

    data class OpenProduct(val id: ProductId) : FavoritesUiIntent

    /** Tapping the heart on a favorited row un-favorites it (removes from the list). */
    data class ToggleFavorite(val id: ProductId) : FavoritesUiIntent

    data object Retry : FavoritesUiIntent
}
