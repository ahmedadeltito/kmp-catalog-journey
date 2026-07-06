package com.ahmedadeltito.catalog.domain.port

import com.ahmedadeltito.catalog.domain.model.ProductId
import kotlinx.coroutines.flow.Flow

/**
 * The domain's contract for the "favorites" feature.
 *
 * ### The optimistic-write-with-rollback pattern
 *
 * When the user taps a heart:
 *   1. [toggleFavorite] mutates the local cache immediately — the UI lights up before any
 *      network call happens.
 *   2. The concrete adapter schedules a background sync (WorkManager under the hood).
 *   3. If the sync eventually succeeds, the cache is marked `Synced` — nothing UI-visible
 *      changes because from the user's POV it was always favorited.
 *   4. If the sync fails terminally (bad request, auth error), the adapter rolls back the
 *      local write and the heart goes back to grey. Optionally emits an error event to the
 *      surrounding app-level error bus.
 *
 * The [ToggleFavoriteOutcome] return value tells callers what happened right now — the
 * eventual sync outcome is fire-and-forget from their perspective.
 *
 * ### Why "favorites" isn't a field on [Product][com.ahmedadeltito.catalog.domain.model.Product]
 *
 * A product's "favorited" state is user-specific and mutation-intensive; embedding it on
 * `Product` would couple the product cache to user state and force a full product-list
 * rewrite every time a heart flips. Two orthogonal streams (products + favorites) combined
 * at the ViewModel keeps concerns separate and reactivity cheap.
 */
interface FavoriteRepositoryPort {

    /**
     * Reactive stream of favorited product IDs. Includes both `Pending` (locally toggled but
     * not yet synced to the server) and `Synced` favorites — from the UI's perspective both
     * are "the user has favorited this product".
     */
    fun observeFavorites(): Flow<Set<ProductId>>

    /**
     * Convenience stream for a single product. Same underlying data as [observeFavorites],
     * scoped to one product for the detail screen.
     */
    fun observeIsFavorite(id: ProductId): Flow<Boolean>

    /**
     * Toggle the favorite state of [id]:
     *   * If not currently favorited → add locally (`Pending`), schedule background sync,
     *     return [ToggleFavoriteOutcome.Added].
     *   * If currently favorited → remove locally, schedule background sync, return
     *     [ToggleFavoriteOutcome.Removed].
     *
     * Returns synchronously after the local write completes. The background sync is
     * fire-and-forget from the caller's perspective.
     *
     * Throws `DomainError` only if the local write itself fails (e.g., DB corruption).
     * Network failures are handled by the background worker, not surfaced here.
     */
    suspend fun toggleFavorite(id: ProductId): ToggleFavoriteOutcome
}

/**
 * What happened to the local cache after a [FavoriteRepositoryPort.toggleFavorite] call.
 * The server may still reject the write — but that's the sync worker's problem, not the
 * caller's.
 */
enum class ToggleFavoriteOutcome { Added, Removed }
