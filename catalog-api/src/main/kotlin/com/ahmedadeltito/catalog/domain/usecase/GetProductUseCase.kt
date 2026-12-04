package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort

/**
 * Returns a single product for the detail screen.
 *
 * As with `ListProductsUseCase`, this is deliberately thin in Week 1. It becomes the natural
 * seam for combining sources ("stock check" + "product info") once we introduce more capabilities.
 *
 * Week 3B: constructed by Dagger via `CatalogModule.provideGetProductUseCase`. No `@Inject`
 * annotation here so `:catalog-api` stays a Dagger-free module.
 */
class GetProductUseCase(
    private val repository: ProductRepositoryPort
) {
    suspend operator fun invoke(id: ProductId): Product = repository.getProduct(id)
}
