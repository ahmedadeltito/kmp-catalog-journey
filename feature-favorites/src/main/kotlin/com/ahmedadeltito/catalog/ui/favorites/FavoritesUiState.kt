package com.ahmedadeltito.catalog.ui.favorites

import com.ahmedadeltito.catalog.domain.model.ProductListItem

/**
 * Everything the Favorites screen can be showing. Same four-canonical-states shape as
 * `ProductListUiState` — Loading / Empty / Loaded / Error — because favoritable-product-lists
 * are still just lists.
 *
 * Loading is short: it's really just "we haven't observed the first cache emission yet". If
 * the cache turns out to be non-empty, we flip straight to Loaded. If it's empty, we flip
 * to Empty.
 */
sealed interface FavoritesUiState {

    data object Loading : FavoritesUiState

    data object Empty : FavoritesUiState

    data class Loaded(val items: List<ProductListItem>) : FavoritesUiState

    data class Error(
        val message: String,
        val canRetry: Boolean = true
    ) : FavoritesUiState
}
