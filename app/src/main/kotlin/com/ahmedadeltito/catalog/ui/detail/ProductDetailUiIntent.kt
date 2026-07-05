package com.ahmedadeltito.catalog.ui.detail

sealed interface ProductDetailUiIntent {
    data object Retry : ProductDetailUiIntent
    data object Back : ProductDetailUiIntent
}
