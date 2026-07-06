package com.ahmedadeltito.catalog.domain.plugin

import com.ahmedadeltito.catalog.data.FavoriteRepository
import com.ahmedadeltito.catalog.data.FavoriteSyncGatewayImpl
import com.ahmedadeltito.catalog.data.ProductRepository
import com.ahmedadeltito.catalog.data.decorator.LogSink
import com.ahmedadeltito.catalog.data.decorator.LoggingProductRepository
import com.ahmedadeltito.catalog.data.decorator.RetryPolicy
import com.ahmedadeltito.catalog.data.decorator.RetryingProductRepository
import com.ahmedadeltito.catalog.domain.CatalogComponent
import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.FavoriteSyncGateway
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.port.SyncScheduler
import com.ahmedadeltito.catalog.domain.usecase.ObserveFavoriteProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.ObserveProductDetailUseCase
import com.ahmedadeltito.catalog.domain.usecase.ObserveProductListUseCase
import com.ahmedadeltito.catalog.domain.usecase.RefreshProductUseCase
import com.ahmedadeltito.catalog.domain.usecase.RefreshProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.SearchProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.ToggleFavoriteUseCase
import com.ahmedadeltito.catalog.network.api.ServiceFactory
import com.ahmedadeltito.catalog.shared.ProductLookupPort
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.ProductCache
import com.ahmedadeltito.catalog.toggles.api.CatalogToggles
import com.ahmedadeltito.catalog.toggles.api.Toggles
import com.ahmedadeltito.catalog.toggles.api.isEnabled
import dagger.Module
import dagger.Provides
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * Dagger wiring for the catalog plugin (moved from `:catalog-impl` in the Week 5 refactor).
 *
 * ### Structure
 *
 * Two composition chains under this module:
 *
 * 1. **ProductRepositoryPort** — the decorator stack (`Retrying(Logging(Real))`) fanning
 *    out to the reactive cache. `@Qualifier`-annotated `@Provides` methods build each layer
 *    individually. The unqualified `ProductRepositoryPort` binding is whichever decoration
 *    the toggle currently asks for.
 *
 *    Flipping `CatalogToggles.NetworkRetryEnabled` in `local.properties` and reinstalling
 *    produces a visibly different logcat trace on network failures — no `if` in production
 *    code paths, the wiring itself changes shape.
 *
 * 2. **FavoriteRepositoryPort + FavoriteSyncGateway** — the Week 4 favorites path.
 *    Repository writes to the cache and schedules a background sync; the gateway is what
 *    the worker calls to actually POST/DELETE against restdb.
 *
 * ### Week 5 refactor changes
 *
 *   * Manual construction (`ProductRepository(serviceFactory, cache)`) instead of
 *     `@Inject constructor` — `:catalog-impl` no longer participates in Dagger's graph.
 *   * The bindings that were previously implicit (via `@Inject` on the classes) are now
 *     explicit `@Provides` methods reading their dependencies from the graph.
 *   * Added a `@Provides fun provideCatalogComponent` that aggregates every use case + port
 *     into the [CatalogComponent] interface — that's the plugin's public API.
 *
 * Every binding here is `@Singleton`. There's exactly one repository chain per app; there's
 * exactly one favorite repository per app.
 */
@Module
object CatalogModule {

    // -----------------------------------------------------------------------------------------
    // Product repository decorator chain
    // -----------------------------------------------------------------------------------------

    /** The raw adapter — cache-first, talks to restdb on refresh. */
    @Provides
    @Singleton
    @Real
    fun provideRealRepository(
        serviceFactory: ServiceFactory,
        cache: ProductCache
    ): ProductRepositoryPort = ProductRepository(serviceFactory = serviceFactory, cache = cache)

    /** [Real] wrapped in logging. Every `refresh*` / `searchProducts` call gets a logcat entry. */
    @Provides
    @Singleton
    @Logged
    fun provideLoggedRepository(
        @Real real: ProductRepositoryPort,
        log: LogSink
    ): ProductRepositoryPort = LoggingProductRepository(delegate = real, log = log)

    /**
     * The one binding downstream code injects. When retry is enabled (default), returns
     * `Retrying(Logged(Real))`. When disabled, returns `Logged(Real)` — the retry decorator
     * simply isn't in the chain, no runtime `if` needed anywhere else.
     */
    @Provides
    @Singleton
    fun provideProductRepository(
        @Logged logged: ProductRepositoryPort,
        toggles: Toggles
    ): ProductRepositoryPort =
        if (toggles.isEnabled(CatalogToggles.NetworkRetryEnabled)) {
            RetryingProductRepository(delegate = logged, policy = RetryPolicy())
        } else {
            logged
        }

    // -----------------------------------------------------------------------------------------
    // Favorites (Week 4)
    // -----------------------------------------------------------------------------------------

    @Provides
    @Singleton
    fun provideFavoriteRepository(
        cache: FavoriteCache,
        syncScheduler: SyncScheduler
    ): FavoriteRepositoryPort = FavoriteRepository(cache = cache, syncScheduler = syncScheduler)

    @Provides
    @Singleton
    fun provideFavoriteSyncGateway(serviceFactory: ServiceFactory): FavoriteSyncGateway =
        FavoriteSyncGatewayImpl(serviceFactory = serviceFactory)

    // -----------------------------------------------------------------------------------------
    // Use cases
    // -----------------------------------------------------------------------------------------

    @Provides
    @Singleton
    fun provideObserveProductListUseCase(
        products: ProductRepositoryPort,
        favorites: FavoriteRepositoryPort
    ): ObserveProductListUseCase = ObserveProductListUseCase(products, favorites)

    @Provides
    @Singleton
    fun provideObserveProductDetailUseCase(
        products: ProductRepositoryPort,
        favorites: FavoriteRepositoryPort
    ): ObserveProductDetailUseCase = ObserveProductDetailUseCase(products, favorites)

    @Provides
    @Singleton
    fun provideObserveFavoriteProductsUseCase(
        products: ProductRepositoryPort,
        favorites: FavoriteRepositoryPort
    ): ObserveFavoriteProductsUseCase = ObserveFavoriteProductsUseCase(products, favorites)

    @Provides
    @Singleton
    fun provideRefreshProductsUseCase(
        products: ProductRepositoryPort
    ): RefreshProductsUseCase = RefreshProductsUseCase(products)

    @Provides
    @Singleton
    fun provideRefreshProductUseCase(
        products: ProductRepositoryPort
    ): RefreshProductUseCase = RefreshProductUseCase(products)

    @Provides
    @Singleton
    fun provideSearchProductsUseCase(
        products: ProductRepositoryPort,
        favorites: FavoriteRepositoryPort
    ): SearchProductsUseCase = SearchProductsUseCase(products, favorites)

    @Provides
    @Singleton
    fun provideToggleFavoriteUseCase(
        favorites: FavoriteRepositoryPort
    ): ToggleFavoriteUseCase = ToggleFavoriteUseCase(favorites)

    // -----------------------------------------------------------------------------------------
    // Cross-feature adapter — implements shared-api's ProductLookupPort so cart (and any
    // future consumer) can look up product display info without depending on :catalog-api.
    // -----------------------------------------------------------------------------------------

    @Provides
    @Singleton
    fun provideProductLookupPort(
        productRepository: ProductRepositoryPort
    ): ProductLookupPort = ProductLookupAdapter(productRepository = productRepository)

    // -----------------------------------------------------------------------------------------
    // The plugin's public component — what downstream consumers see
    // -----------------------------------------------------------------------------------------

    @Provides
    @Singleton
    fun provideCatalogComponent(
        productRepository: ProductRepositoryPort,
        favoriteRepository: FavoriteRepositoryPort,
        favoriteSyncGateway: FavoriteSyncGateway,
        observeProductList: ObserveProductListUseCase,
        observeProductDetail: ObserveProductDetailUseCase,
        observeFavoriteProducts: ObserveFavoriteProductsUseCase,
        refreshProducts: RefreshProductsUseCase,
        refreshProduct: RefreshProductUseCase,
        searchProducts: SearchProductsUseCase,
        toggleFavorite: ToggleFavoriteUseCase
    ): CatalogComponent = object : CatalogComponent {
        override val productRepository = productRepository
        override val favoriteRepository = favoriteRepository
        override val favoriteSyncGateway = favoriteSyncGateway
        override val observeProductListUseCase = observeProductList
        override val observeProductDetailUseCase = observeProductDetail
        override val observeFavoriteProductsUseCase = observeFavoriteProducts
        override val refreshProductsUseCase = refreshProducts
        override val refreshProductUseCase = refreshProduct
        override val searchProductsUseCase = searchProducts
        override val toggleFavoriteUseCase = toggleFavorite
    }

    /** Qualifier for the raw, undecorated product repository. Never injected outside this module. */
    @Qualifier
    @Retention(AnnotationRetention.RUNTIME)
    annotation class Real

    /** Qualifier for the logging-decorated layer. Never injected outside this module. */
    @Qualifier
    @Retention(AnnotationRetention.RUNTIME)
    annotation class Logged
}
