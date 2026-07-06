package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.ProductListItem
import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.ahmedadeltito.catalog.domain.search.SortStrategy
import kotlinx.coroutines.flow.first

/**
 * Combines the Factory-produced [SearchQuery] with the currently-selected [SortStrategy]
 * and annotates each result with the user's favorite state.
 *
 * ### Week 4 change: cache-first search
 *
 * Search now goes through the cache (`observeProducts().first()` for a snapshot). No
 * network round-trip. Fast, works offline, matches the intuition that search should feel
 * instant. If the cache is stale, the ObserveProductList refresh cycle will fix it — but
 * search itself never blocks on a network call.
 *
 * ### Why "search returns ProductListItem"
 *
 * Search results appear in a list identical in look to the main product list, hearts and
 * all. Returning `ProductListItem` from the use case saves each ViewModel from re-doing
 * the "combine with favorites" join.
 */
class SearchProductsUseCase(
    private val products: ProductRepositoryPort,
    private val favorites: FavoriteRepositoryPort
) {
    suspend operator fun invoke(
        query: SearchQuery,
        sort: SortStrategy
    ): List<ProductListItem> {
        if (query is SearchQuery.Empty) return emptyList()
        val matches = products.searchProducts(query)
        val sorted = sort.apply(matches)
        val favoriteIds = favorites.observeFavorites().first()
        return sorted.map { ProductListItem(it, isFavorite = it.id in favoriteIds) }
    }
}
