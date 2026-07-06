package com.ahmedadeltito.catalog.kernel.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.SyncScheduler
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * WorkManager-backed implementation of [SyncScheduler].
 *
 * ### The three guarantees we care about
 *
 *   1. **Unique per product** — `KEEP` policy on the unique work name means rapid tap-tap-tap
 *      on the same heart doesn't pile up jobs. WorkManager coalesces to one.
 *   2. **Network constraint** — no point running the sync while the device is offline;
 *      WorkManager parks the job until connectivity returns.
 *   3. **Exponential backoff** — same shape as the in-process `RetryingProductRepository`.
 *      Baseline 10s, doubles each attempt. WorkManager caps at ~5 hours; after that the job
 *      is considered terminal and the worker's rollback path fires.
 *
 * ### KMP note
 *
 * This class is intentionally the only Android-flavored piece of the sync story. When Week 6
 * migrates to KMP, this file becomes `androidMain`-only and a sibling iOS adapter (backed by
 * BGTaskScheduler) satisfies the same [SyncScheduler] port. Zero domain-layer changes.
 */
@Singleton
class WorkManagerSyncScheduler @Inject constructor(
    private val context: Context
) : SyncScheduler {

    override fun scheduleFavoriteSync(id: ProductId) {
        val request = OneTimeWorkRequestBuilder<SyncFavoriteWorker>()
            .setConstraints(networkConstraint)
            .setBackoffCriteria(
                backoffPolicy = BackoffPolicy.EXPONENTIAL,
                backoffDelay = 10,
                timeUnit = TimeUnit.SECONDS
            )
            .setInputData(Data.Builder().putString(SyncFavoriteWorker.KEY_PRODUCT_ID, id.value).build())
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                uniqueName(id),
                // KEEP so we don't pile up duplicates. The worker always reads the CURRENT
                // desired state from the cache, so a coalesced job still ends up doing the
                // right thing (add-then-remove nets out to the cache state at run time).
                ExistingWorkPolicy.KEEP,
                request
            )
    }

    override fun scheduleReconcileAll() {
        val request = OneTimeWorkRequestBuilder<ReconcileFavoritesWorker>()
            .setConstraints(networkConstraint)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context)
            .enqueueUniqueWork(
                RECONCILE_UNIQUE_NAME,
                ExistingWorkPolicy.KEEP,
                request
            )
    }

    private companion object {
        val networkConstraint: Constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        fun uniqueName(id: ProductId): String = "sync-favorite-${id.value}"

        const val RECONCILE_UNIQUE_NAME = "reconcile-favorites"
    }
}
