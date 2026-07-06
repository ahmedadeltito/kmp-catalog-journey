package com.ahmedadeltito.catalog.ui.detail

sealed interface ProductDetailUiIntent {
    data object Retry : ProductDetailUiIntent
    data object Back : ProductDetailUiIntent
    /** Tap the heart in the top bar — fire-and-forget toggle. */
    data object ToggleFavorite : ProductDetailUiIntent
}
