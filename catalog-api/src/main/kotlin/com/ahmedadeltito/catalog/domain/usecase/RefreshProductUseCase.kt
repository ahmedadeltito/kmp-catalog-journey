package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort

/**
 * Refresh a single product by id. Called on the detail screen to top up potentially-stale
 * row data with a fresh, authoritative copy.
 */
class RefreshProductUseCase(
    private val repository: ProductRepositoryPort
) {
    suspend operator fun invoke(id: ProductId) {
        repository.refreshProduct(id)
    }
}
