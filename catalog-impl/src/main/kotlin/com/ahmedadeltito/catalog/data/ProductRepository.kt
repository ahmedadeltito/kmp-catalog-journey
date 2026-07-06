package com.ahmedadeltito.catalog.data

import com.ahmedadeltito.catalog.data.remote.RestdbProductApiService
import com.ahmedadeltito.catalog.data.remote.mapper.ProductMapper.toDomain
import com.ahmedadeltito.catalog.data.remote.mapper.ProductMapper.toDomainOrNull
import com.ahmedadeltito.catalog.data.remote.toDomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.ahmedadeltito.catalog.network.api.ServiceFactory
import com.ahmedadeltito.catalog.network.api.create
import com.ahmedadeltito.catalog.storage.api.ProductCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Cache-first product repository (Week 4).
 *
 * ### Shape
 *
 *   * `observeProducts()` / `observeProduct(id)` → straight-through to the cache. The UI
 *     reads from Room, never from Retrofit.
 *   * `refreshProducts()` / `refreshProduct(id)` → hit the network, upsert into the cache.
 *     Observers pick up the change automatically thanks to Room's `Flow`-returning `@Query`.
 *   * `searchProducts(query)` → cache-snapshot filter. No network round-trip. Fast, works
 *     offline, matches the intuition that search should feel instant.
 *
 * ### What changed from Week 3B
 *
 * Before Week 4, this class was just a Retrofit wrapper — every read hit the network. That
 * shape doesn't survive first contact with a spotty subway commute. The Week 4 refactor
 * moves the cache to source-of-truth status and demotes the network to "the thing that
 * refills the cache when we ask it to".
 *
 * ### What stayed the same
 *
 *   * Framework exceptions still get mapped to `DomainError` via `toDomainError`.
 *   * The port stays framework-free. Downstream code (use cases, ViewModels) is oblivious
 *     to the cache-first pivot.
 *   * The decorator chain (Logging, Retrying) still wraps this class — see `CatalogModule`.
 */
class ProductRepository @Inject constructor(
    serviceFactory: ServiceFactory,
    private val cache: ProductCache
) : ProductRepositoryPort {

    private val api: RestdbProductApiService = serviceFactory.create()

    // ---- Reactive reads --------------------------------------------------------------------
    override fun observeProducts(): Flow<List<Product>> = cache.observeProducts()

    override fun observeProduct(id: ProductId): Flow<Product?> = cache.observeProduct(id)

    // ---- Refresh (side-effecty; observers pick up the resulting cache mutation) ------------
    override suspend fun refreshProducts() {
        val fresh = try {
            api.listProducts().mapNotNull { it.toDomainOrNull() }
        } catch (t: Throwable) {
            throw t.toDomainError()
        }
        cache.replaceAll(fresh)
    }

    override suspend fun refreshProduct(id: ProductId) {
        val fresh = try {
            api.getProduct(id.value).toDomain()
        } catch (t: Throwable) {
            throw t.toDomainError()
        }
        cache.upsert(fresh)
    }

    // ---- Cache-snapshot search -------------------------------------------------------------
    override suspend fun searchProducts(query: SearchQuery): List<Product> {
        if (query is SearchQuery.Empty) return emptyList()
        val all = cache.observeProducts().first()   // snapshot at time of call
        return when (query) {
            SearchQuery.Empty -> emptyList()
            is SearchQuery.FreeText -> all.filter { it.matchesFreeText(query.text) }
            is SearchQuery.Category -> all.filter { it.category == query.category }
        }
    }

    private fun Product.matchesFreeText(text: String): Boolean {
        val needle = text.lowercase()
        return name.lowercase().contains(needle) || description.lowercase().contains(needle)
    }
}
