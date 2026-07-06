package com.ahmedadeltito.catalog.kernel.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ahmedadeltito.catalog.domain.port.SyncScheduler
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

/**
 * On-startup reconciliation worker. Walks the pending-favorites set from the local cache and
 * schedules a `SyncFavoriteWorker` for each — flushing anything that was queued while the
 * app was offline in previous sessions.
 *
 * This is what makes the offline-first pattern actually complete: without this worker, a
 * favorite toggled while offline and then never re-toggled would remain `Pending` forever.
 * With it, every cold app start does a quick catchup pass.
 *
 * Cheap on the happy path — the pending set is almost always empty.
 */
class ReconcileFavoritesWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val favoriteCache: FavoriteCache,
    private val scheduler: SyncScheduler
) : CoroutineWorker(appContext, workerParams) {

    @AssistedFactory
    interface Factory {
        fun create(appContext: Context, params: WorkerParameters): ReconcileFavoritesWorker
    }

    override suspend fun doWork(): Result {
        val pending = favoriteCache.observePending().first()
        pending.forEach { scheduler.scheduleFavoriteSync(it) }
        return Result.success()
    }
}
