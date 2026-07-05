package com.ahmedadeltito.catalog.ui.list

import com.ahmedadeltito.catalog.domain.model.Product

/**
 * Every possible thing the Product List screen can be showing. Modelled as a **sealed hierarchy**
 * so the Composable has to handle every case — no "loading state I forgot to draw" bugs.
 *
 * The four canonical states from the Feature Design Principles deck: Empty / Loading / Loaded / Error.
 */
sealed interface ProductListUiState {

    data object Loading : ProductListUiState

    data object Empty : ProductListUiState

    data class Loaded(
        val products: List<Product>,
        val isRefreshing: Boolean = false
    ) : ProductListUiState

    data class Error(
        val message: String,
        val canRetry: Boolean = true
    ) : ProductListUiState
}
