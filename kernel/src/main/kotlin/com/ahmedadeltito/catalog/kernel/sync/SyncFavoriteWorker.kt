package com.ahmedadeltito.catalog.kernel.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.FavoriteSyncGateway
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.SyncState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject

/**
 * Background worker that reconciles one favorite mutation with the server.
 *
 * ### Algorithm
 *
 *   1. Read the current cache state for the target productId:
 *        * If present with state `Pending` → user wants this favorited on the server too.
 *          Call `gateway.pushAdded(id)`. On success, `cache.markSynced(id)`.
 *        * If absent → user has un-favorited (or never favorited on this device).
 *          Call `gateway.pushRemoved(id)`. On success, done — the cache is already correct.
 *        * If present with state `Synced` → nothing to do (a coalesced job that no longer
 *          reflects a pending mutation). Return success.
 *   2. On transient failure ([DomainError.Network], [DomainError.Server]) → `Result.retry()`.
 *      WorkManager will apply exponential backoff and try again when the network is up.
 *   3. On terminal failure (NotFound, Parsing, Unknown) → roll back the local write and
 *      return `Result.failure()`. The UI's `Flow` observation picks up the cache change and
 *      the heart flips back automatically.
 *
 * ### Why AssistedInject
 *
 * WorkManager instantiates the worker via a [WorkerFactory]; it needs `Context` and
 * `WorkerParameters` at construction time (assisted) plus Dagger-provided dependencies
 * (unassisted). AssistedInject is Dagger's answer — see [CatalogWorkerFactory] for how the
 * factory is registered.
 */
class SyncFavoriteWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val cache: FavoriteCache,
    private val gateway: FavoriteSyncGateway
) : CoroutineWorker(appContext, workerParams) {

    @AssistedFactory
    interface Factory {
        fun create(appContext: Context, params: WorkerParameters): SyncFavoriteWorker
    }

    override suspend fun doWork(): Result {
        val rawId = inputData.getString(KEY_PRODUCT_ID) ?: return Result.failure()
        val id = ProductId(rawId)

        val cachedIds = cache.snapshot()
        val isPresentLocally = id in cachedIds

        return try {
            if (isPresentLocally) {
                gateway.pushAdded(id)
                cache.markSynced(id)
            } else {
                gateway.pushRemoved(id)
                // cache is already in the correct state
            }
            Result.success()
        } catch (e: DomainError) {
            if (e.isTransient()) {
                Result.retry()
            } else {
                rollback(id, isPresentLocally)
                Result.failure()
            }
        }
    }

    private suspend fun rollback(id: ProductId, wasPresentLocally: Boolean) {
        if (wasPresentLocally) {
            // We tried to push "added"; server rejected → revert local add.
            cache.remove(id)
        } else {
            // We tried to push "removed"; server rejected → revert local remove.
            cache.add(id, SyncState.Synced)
        }
    }

    private fun DomainError.isTransient(): Boolean = when (this) {
        DomainError.Network, DomainError.Server -> true
        DomainError.NotFound, DomainError.Parsing, is DomainError.Unknown -> false
    }

    companion object {
        const val KEY_PRODUCT_ID = "productId"
    }
}
