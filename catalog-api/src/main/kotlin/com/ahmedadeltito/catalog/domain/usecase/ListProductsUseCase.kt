package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort

/**
 * Returns the products to show on the list screen.
 *
 * Week 1 is intentionally thin — it just delegates to the repository. As soon as we introduce
 * filtering, sorting, availability rules, or offline merging (Weeks 4, 5, 6), the use case is
 * where that logic goes. The ViewModel never gets to see raw repository output.
 *
 * Week 3B: no `@Inject` annotation on purpose — `:catalog-api` stays a Dagger-free zone
 * (pure Kotlin, zero third-party deps beyond coroutines). Instead, `CatalogModule` in
 * `:catalog-impl` exposes this class via a `@Provides` method. Trades one line of
 * boilerplate for keeping the domain module framework-free.
 */
class ListProductsUseCase(
    private val repository: ProductRepositoryPort
) {
    suspend operator fun invoke(): List<Product> = repository.listProducts()
}
