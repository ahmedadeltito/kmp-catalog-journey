package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.ProductListItem
import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Reactive list of `ProductListItem` for the list screen — products annotated with the
 * current user's favorite state.
 *
 * ### Why this belongs in a use case (not the ViewModel)
 *
 * "Product + favorite state" is a domain-level composition, not a UI concern. Multiple
 * ViewModels want the same view (List, Search, Favorites), and duplicating the `combine`
 * across them:
 *   * Introduces subtle drift (someone changes the flatMap order in one but not the others).
 *   * Makes the domain rules invisible ("what does 'favorite' mean when the product is out
 *     of stock?" — the answer belongs here, not in three ViewModels).
 *
 * Centralizing the composition here means every screen sees the same shape and every future
 * enrichment (recently-viewed boosting, discount overlays) has one home.
 *
 * The `combine` re-runs whenever *either* underlying stream emits, so a favorite tap
 * refreshes the whole list instantly — the ViewModel gets a fresh `List<ProductListItem>`
 * with just one item flipped, and Compose diffing handles the rest.
 */
class ObserveProductListUseCase(
    private val products: ProductRepositoryPort,
    private val favorites: FavoriteRepositoryPort
) {
    operator fun invoke(): Flow<List<ProductListItem>> =
        combine(
            products.observeProducts(),
            favorites.observeFavorites()
        ) { products, favoriteIds ->
            products.map { product ->
                ProductListItem(product, isFavorite = product.id in favoriteIds)
            }
        }
}
