package com.ahmedadeltito.catalog.ui.cart

/**
 * Everything the Cart screen can be showing. Follows the four-canonical-states shape used
 * by every other list screen — Loading / Empty / Loaded / Error — but there's no true
 * "Error" case for cart (all mutations are local), so it's kept for symmetry only.
 */
sealed interface CartUiState {

    /** First render, before the cache has emitted. */
    data object Loading : CartUiState

    /** Cart is empty — show the "Your cart is empty" CTA. */
    data object Empty : CartUiState

    /**
     * Cart has one or more rows.
     *
     * [snapshot] carries the joined rows + pre-computed total, so the screen doesn't have
     * to recompute totals on every recomposition.
     */
    data class Loaded(val snapshot: CartSnapshot) : CartUiState
}
