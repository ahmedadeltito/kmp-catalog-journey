package com.ahmedadeltito.catalog.ui.detail

import com.ahmedadeltito.catalog.domain.model.ProductListItem

sealed interface ProductDetailUiState {

    data object Loading : ProductDetailUiState

    /** `item` carries both the product and the current favorite state (from the combined flow). */
    data class Loaded(
        val item: ProductListItem,
        val isRefreshing: Boolean = false
    ) : ProductDetailUiState

    data class Error(
        val message: String,
        val canRetry: Boolean = true
    ) : ProductDetailUiState
}
