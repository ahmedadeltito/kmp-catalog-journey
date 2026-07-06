package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.ahmedadeltito.catalog.domain.search.SortStrategy

/**
 * Combines the Factory (already resolved to a [SearchQuery] by the ViewModel via
 * `SearchQueryFactory`) with the Strategy (the currently-selected [SortStrategy]).
 *
 * The use case:
 *   1. Delegates to the repository for the raw matches.
 *   2. Hands the result to the strategy for ordering.
 *
 * That's it. Both concerns live behind interfaces, so we can add pagination, dedup, "recently
 * viewed" boosting, etc. later without touching the ViewModel.
 *
 * Week 3B: constructed by Dagger via `CatalogModule.provideSearchProductsUseCase`. No
 * `@Inject` annotation here so `:catalog-api` stays a Dagger-free module.
 */
class SearchProductsUseCase(
    private val repository: ProductRepositoryPort
) {
    suspend operator fun invoke(
        query: SearchQuery,
        sort: SortStrategy
    ): List<Product> {
        if (query is SearchQuery.Empty) return emptyList()
        val matches = repository.searchProducts(query)
        return sort.apply(matches)
    }
}
