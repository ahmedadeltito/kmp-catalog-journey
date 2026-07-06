package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.model.ProductListItem
import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Reactive `ProductListItem` for the detail screen. Emits `null` while the product is not
 * yet cached (a cold detail-screen open before a refresh completes), then the real
 * `ProductListItem` once it is.
 *
 * The favorite state flips instantly when the user taps the heart in the top bar — same
 * mechanism as [ObserveProductListUseCase], just scoped to one id.
 */
class ObserveProductDetailUseCase(
    private val products: ProductRepositoryPort,
    private val favorites: FavoriteRepositoryPort
) {
    operator fun invoke(id: ProductId): Flow<ProductListItem?> =
        combine(
            products.observeProduct(id),
            favorites.observeIsFavorite(id)
        ) { product, isFavorite ->
            product?.let { ProductListItem(it, isFavorite = isFavorite) }
        }
}
