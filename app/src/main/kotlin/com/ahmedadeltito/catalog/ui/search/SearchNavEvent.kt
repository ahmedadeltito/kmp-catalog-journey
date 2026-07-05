package com.ahmedadeltito.catalog.ui.search

import com.ahmedadeltito.catalog.domain.model.ProductId

sealed interface SearchNavEvent {
    data class NavigateToDetail(val id: ProductId) : SearchNavEvent
}
