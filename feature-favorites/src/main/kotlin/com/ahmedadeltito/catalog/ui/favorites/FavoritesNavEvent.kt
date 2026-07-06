package com.ahmedadeltito.catalog.ui.favorites

import com.ahmedadeltito.catalog.domain.model.ProductId

sealed interface FavoritesNavEvent {
    data class NavigateToDetail(val id: ProductId) : FavoritesNavEvent
}
