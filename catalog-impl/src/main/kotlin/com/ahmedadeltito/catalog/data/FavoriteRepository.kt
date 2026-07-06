package com.ahmedadeltito.catalog.data

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.SyncScheduler
import com.ahmedadeltito.catalog.domain.port.ToggleFavoriteOutcome
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.SyncState
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Optimistic-write favorite repository.
 *
 * ### The tap-to-heart sequence
 *
 *   1. User taps the heart.
 *   2. `toggleFavorite(id)` runs. Reads the current cache state.
 *      * If already favorited → `cache.remove(id)`. Returns `Removed`.
 *      * If not favorited yet → `cache.add(id, Pending)`. Returns `Added`.
 *   3. `syncScheduler.scheduleFavoriteSync(id)` fires. WorkManager (or a future iOS
 *      BGTaskScheduler adapter) picks up the job, respecting network constraints and
 *      exponential backoff.
 *   4. The user sees the heart flip instantly — before any network round-trip completes.
 *      Because the cache is `Flow`-based, every screen displaying this product updates
 *      simultaneously.
 *   5. The worker eventually runs. On success it calls `cache.markSynced(id)` (for Added)
 *      or leaves the (already-absent) row alone (for Removed). On terminal failure it
 *      rolls back — undoing the local write.
 *
 * ### Why the worker owns the rollback
 *
 * `toggleFavorite` returns as soon as the local mutation is durable. From the ViewModel's
 * perspective, the mutation "succeeded" the moment the cache confirms. Whether the server
 * eventually agrees is a separate story that plays out asynchronously — and it's the sync
 * layer's job to unwind the local state if the server rejects.
 *
 * That separation is what lets the UI stay snappy: no `loading` spinners on heart taps, no
 * animations waiting on a network fence.
 */
class FavoriteRepository @Inject constructor(
    private val cache: FavoriteCache,
    private val syncScheduler: SyncScheduler
) : FavoriteRepositoryPort {

    override fun observeFavorites(): Flow<Set<ProductId>> = cache.observeFavorites()

    override fun observeIsFavorite(id: ProductId): Flow<Boolean> = cache.observeIsFavorite(id)

    override suspend fun toggleFavorite(id: ProductId): ToggleFavoriteOutcome {
        val currentlyFavorited = cache.snapshot().contains(id)
        val outcome = if (currentlyFavorited) {
            cache.remove(id)
            ToggleFavoriteOutcome.Removed
        } else {
            cache.add(id, SyncState.Pending)
            ToggleFavoriteOutcome.Added
        }
        syncScheduler.scheduleFavoriteSync(id)
        return outcome
    }
}
