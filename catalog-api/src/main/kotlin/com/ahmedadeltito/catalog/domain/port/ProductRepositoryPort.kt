package com.ahmedadeltito.catalog.domain.port

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import kotlinx.coroutines.flow.Flow

/**
 * The domain's contract for reading products.
 *
 * ### Week 4 reshape: `suspend` reads → reactive `observe` + explicit `refresh`
 *
 * Before Week 4 the port had a single `suspend fun listProducts()` that hit the network
 * every time. That's the wrong shape for an offline-first app — the UI would either block
 * on every launch or drop stale-but-usable data on the floor whenever the network hiccuped.
 *
 * The new shape separates two questions:
 *   * **"What products should the UI show right now?"** — [observeProducts]. Cache-first,
 *     reactive. Emits immediately with whatever is cached (empty on first launch), then
 *     re-emits whenever the cache changes. This is what every screen subscribes to.
 *   * **"Go fetch fresh data from the network."** — [refreshProducts]. Explicit, side-effecty,
 *     called by ViewModels on init, pull-to-refresh, or after a mutation. Success updates
 *     the cache, which flows out to observers automatically.
 *
 * Adapters that satisfy this port are free to implement `observeProducts` any way they like
 * (Room `Flow`, in-memory `StateFlow`, a fake in tests). The port stays honest.
 *
 * ### Rules for ports (unchanged)
 *   * Return domain types, never DTOs.
 *   * Throw `DomainError` (via mapping in the adapter), never framework exceptions.
 *   * Suspend functions here — coroutines are a Kotlin concern, not a framework one.
 */
interface ProductRepositoryPort {

    /**
     * Reactive stream of the cached product list. Emits immediately with cached data (empty
     * on cold start), then re-emits whenever the cache mutates — after a [refreshProducts],
     * a background sync, etc.
     */
    fun observeProducts(): Flow<List<Product>>

    /**
     * Reactive stream of one product by id. Emits `null` if the product isn't cached yet
     * (typical during first-load), then the real product once [refreshProduct] populates it.
     */
    fun observeProduct(id: ProductId): Flow<Product?>

    /**
     * Fetch the full product catalog from the network and update the cache atomically.
     * Observers of [observeProducts] see the new list emit automatically.
     *
     * Throws `DomainError` on failure. Callers (typically ViewModels) decide whether to show
     * an error UI or fall through silently (e.g., stale-but-usable cached data present).
     */
    suspend fun refreshProducts()

    /**
     * Fetch one product from the network by id and upsert it into the cache. Used by the
     * detail screen to top up potentially-stale row data with a fresh authoritative copy.
     */
    suspend fun refreshProduct(id: ProductId)

    /**
     * Search products by a strong-typed [SearchQuery]. Week 4 operates over the cache
     * snapshot — no network round-trip. Fast, works offline, matches the UX intuition that
     * search should feel instant.
     *
     * Returns an empty list for [SearchQuery.Empty]. Callers should short-circuit but the
     * port stays honest if they don't.
     */
    suspend fun searchProducts(query: SearchQuery): List<Product>
}
