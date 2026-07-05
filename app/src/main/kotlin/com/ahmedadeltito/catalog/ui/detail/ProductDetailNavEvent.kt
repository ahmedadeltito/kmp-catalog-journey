package com.ahmedadeltito.catalog.ui.detail

sealed interface ProductDetailNavEvent {
    data object PopBack : ProductDetailNavEvent
}
