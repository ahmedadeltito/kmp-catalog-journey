package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.ProductListItem
import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Reactive list of only the products the user has favorited.
 *
 * ### The `supervisorScope` moment (avoided)
 *
 * A naïve implementation would call two suspend functions and `zip` them. If one fails, both
 * fail. `combine` on two independent Flows sidesteps that entirely — if the favorites cache
 * is empty, we still emit `[]` (not an error). If the product cache is empty, we emit `[]`.
 * Both fully populated → we emit the intersection.
 *
 * ### Edge case: favorited-but-uncached
 *
 * The user might have a `Pending` favorite for a productId that isn't in the product cache
 * anymore (e.g., the merchant deleted the product). Rather than showing an empty tile, this
 * use case simply drops those entries from the list. A more sophisticated version would
 * surface a "Some favorites are unavailable" banner — that's a Week 5+ enhancement.
 */
class ObserveFavoriteProductsUseCase(
    private val products: ProductRepositoryPort,
    private val favorites: FavoriteRepositoryPort
) {
    operator fun invoke(): Flow<List<ProductListItem>> =
        combine(
            products.observeProducts(),
            favorites.observeFavorites()
        ) { products, favoriteIds ->
            products
                .filter { it.id in favoriteIds }
                .map { ProductListItem(it, isFavorite = true) }
        }
}
