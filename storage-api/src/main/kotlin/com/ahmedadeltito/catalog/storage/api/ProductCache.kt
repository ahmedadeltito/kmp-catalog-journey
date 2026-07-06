package com.ahmedadeltito.catalog.storage.api

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import kotlinx.coroutines.flow.Flow

/**
 * The reactive product cache — the app's source of truth for product data.
 *
 * ### The offline-first invariant
 *
 * The UI **always** reads from here, never directly from the network. `observeProducts()`
 * emits immediately with whatever is cached (possibly empty on first launch), then re-emits
 * whenever the cache changes. Refresh becomes a background concern: some caller (usually a
 * repository or a WorkManager job) calls [replaceAll] or [upsert], which flows out to every
 * observing screen automatically.
 *
 * ### What lives inside vs. outside the cache
 *
 * **Inside the cache:**
 *   * The current authoritative product set (from the last successful network fetch)
 *   * A per-product timestamp indicating when it was cached — usable for staleness detection
 *
 * **Outside the cache (repository concern):**
 *   * Whether to trigger a refresh (TTL logic, pull-to-refresh, first-launch load)
 *   * How to map DTOs → domain models (that's the repository's mapping layer)
 *   * Error handling for network failures
 *
 * ### The KMP migration path (Week 6)
 *
 * Every method here uses only pure-Kotlin types (`Flow`, `List`, domain models). The Room
 * implementation in :storage-impl is Android-specific; a KMP-friendly SQLDelight impl can
 * satisfy this same port with zero API changes. That's why this module is pure Kotlin.
 */
interface ProductCache {

    /**
     * Emits the current cached product set, then re-emits on every cache mutation.
     *
     * First subscriber on cold start sees an empty list until [replaceAll] runs — that's the
     * signal to a ViewModel that a refresh should be kicked off. Subsequent subscribers see
     * the last emission immediately (Room's `Flow` semantics via `distinctUntilChanged()`
     * are the underlying mechanism).
     */
    fun observeProducts(): Flow<List<Product>>

    /**
     * Emits the cached product for [id], or `null` if no such product exists in the cache.
     * Re-emits when the specific product mutates.
     */
    fun observeProduct(id: ProductId): Flow<Product?>

    /**
     * Snapshot read for callers who need the current value once (search, migrations, tests).
     * Prefer [observeProducts] for anything UI-facing.
     */
    suspend fun snapshot(): List<Product>

    /**
     * Replace the entire product set with [products]. Used by the repository after a
     * successful full-catalog refresh from the network.
     *
     * Atomic — observers see either the old or the new list, never a half-updated view.
     */
    suspend fun replaceAll(products: List<Product>)

    /**
     * Insert or update a single product. Used by:
     *   * The repository after a single-product fetch (detail screen refresh)
     *   * The favorite sync worker when the server confirms a mutation
     */
    suspend fun upsert(product: Product)

    /**
     * Clear the cache. Not called in production; exists for tests and for a future "sign out"
     * flow that needs to purge user-scoped data.
     */
    suspend fun clear()
}
