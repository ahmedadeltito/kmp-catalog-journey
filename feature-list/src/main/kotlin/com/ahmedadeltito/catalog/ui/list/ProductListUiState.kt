package com.ahmedadeltito.catalog.ui.list

import com.ahmedadeltito.catalog.domain.model.ProductListItem

/**
 * Everything the Product List screen can be showing. Sealed hierarchy so the composable
 * has to handle every case — no "loading state I forgot to draw" bugs.
 *
 * ### Week 4 note
 *
 * Items are `ProductListItem` (product + favorite state) rather than raw `Product` — the
 * combine of the two reactive streams happens in the use case, and the ViewModel gets a
 * screen-ready shape.
 *
 * `isRefreshing` on `Loaded` distinguishes "we already have cached data, but we're
 * hitting the network in the background" from a cold Loading state. This is what makes the
 * offline-first UX feel snappy — we never blank the screen to spinner if we have data.
 */
sealed interface ProductListUiState {

    /** Cold start — cache hasn't emitted yet AND refresh hasn't returned yet. */
    data object Loading : ProductListUiState

    /** Cache emitted an empty list (or refresh succeeded with zero products). */
    data object Empty : ProductListUiState

    data class Loaded(
        val items: List<ProductListItem>,
        val isRefreshing: Boolean = false
    ) : ProductListUiState

    /** Cache is empty AND refresh failed. Distinct from "we have stale data + a background failure". */
    data class Error(
        val message: String,
        val canRetry: Boolean = true
    ) : ProductListUiState
}
