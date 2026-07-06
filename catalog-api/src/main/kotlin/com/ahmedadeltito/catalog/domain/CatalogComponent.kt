package com.ahmedadeltito.catalog.domain

import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.FavoriteSyncGateway
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.usecase.ObserveFavoriteProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.ObserveProductDetailUseCase
import com.ahmedadeltito.catalog.domain.usecase.ObserveProductListUseCase
import com.ahmedadeltito.catalog.domain.usecase.RefreshProductUseCase
import com.ahmedadeltito.catalog.domain.usecase.RefreshProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.SearchProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.ToggleFavoriteUseCase

/**
 * What the catalog plugin exposes to the rest of the app: the product repository, the
 * favorites repository, the sync gateway, and every use case the feature modules need.
 *
 * ### Why the use cases live on this interface
 *
 * A ViewModel doesn't want to know that `ObserveProductListUseCase` is a class that takes
 * a `ProductRepositoryPort` and a `FavoriteRepositoryPort`. It just wants to say "give me
 * one" and start collecting the Flow. Exposing the constructed use cases on
 * [CatalogComponent] hides that assembly detail. The feature module asks for
 * `catalogComponent.observeProductListUseCase`; the plugin decides how to build it.
 *
 * That indirection is what lets Week 6 rewrite the use case machinery (streaming vs.
 * paged, single-shot vs. reactive) without touching the ViewModel constructors.
 */
interface CatalogComponent {

    val productRepository: ProductRepositoryPort

    val favoriteRepository: FavoriteRepositoryPort

    val favoriteSyncGateway: FavoriteSyncGateway

    val observeProductListUseCase: ObserveProductListUseCase

    val observeProductDetailUseCase: ObserveProductDetailUseCase

    val observeFavoriteProductsUseCase: ObserveFavoriteProductsUseCase

    val refreshProductsUseCase: RefreshProductsUseCase

    val refreshProductUseCase: RefreshProductUseCase

    val searchProductsUseCase: SearchProductsUseCase

    val toggleFavoriteUseCase: ToggleFavoriteUseCase
}
// CatalogDependencies is defined in :catalog-plugin because it aggregates OTHER libraries'
// Component interfaces — a cross-plugin reference that would violate `:catalog-api`'s
// "pure Kotlin, no coupling to sibling libraries" invariant. Fan-in is a plugin concern,
// not a port concern.
