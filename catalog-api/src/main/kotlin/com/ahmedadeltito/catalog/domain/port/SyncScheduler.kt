package com.ahmedadeltito.catalog.domain.port

import com.ahmedadeltito.catalog.domain.model.ProductId

/**
 * Domain port for scheduling background syncs.
 *
 * The domain layer knows there's work to do "sometime, when the device is willing" — it
 * doesn't know whether that's WorkManager (Android), BGTaskScheduler (iOS), or a fake
 * that runs immediately (tests). The adapter behind this port picks its poison.
 *
 * The Week 4 Android adapter (`WorkManagerSyncScheduler` in :kernel) enqueues unique work
 * per productId with exponential backoff and a network constraint. Week 6's KMP migration
 * will keep this port unchanged and add an iOS-side adapter that talks to BGTaskScheduler.
 */
interface SyncScheduler {

    /**
     * Schedule a background sync of the favorite state for [id]. If a sync is already
     * pending for the same [id], implementations should coalesce (e.g., WorkManager's
     * `KEEP` policy) rather than pile up duplicate jobs.
     */
    fun scheduleFavoriteSync(id: ProductId)

    /**
     * Trigger a re-scan of all pending favorites. Called on app cold start to reconcile
     * anything that was queued while offline.
     */
    fun scheduleReconcileAll()
}
