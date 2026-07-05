package com.ahmedadeltito.catalog.ui.detail

import com.ahmedadeltito.catalog.domain.model.Product

sealed interface ProductDetailUiState {

    data object Loading : ProductDetailUiState

    data class Loaded(val product: Product) : ProductDetailUiState

    data class Error(
        val message: String,
        val canRetry: Boolean = true
    ) : ProductDetailUiState
}
