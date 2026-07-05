package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort

/**
 * Returns the products to show on the list screen.
 *
 * Week 1 is intentionally thin — it just delegates to the repository. As soon as we introduce
 * filtering, sorting, availability rules, or offline merging (Weeks 4, 5, 6), the use case is
 * where that logic goes. The ViewModel never gets to see raw repository output.
 */
class ListProductsUseCase(
    private val repository: ProductRepositoryPort
) {
    suspend operator fun invoke(): List<Product> = repository.listProducts()
}
