package com.ahmedadeltito.catalog.kernel.sync

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Custom [WorkerFactory] that hands WorkManager Dagger-injected workers.
 *
 * ### Why this exists
 *
 * WorkManager's default factory just calls `Class.newInstance()` on each worker — no DI.
 * That's fine for workers with only `(Context, WorkerParameters)` constructors, but our
 * workers `@Inject` real dependencies (caches, gateways) plus their assisted constructor
 * params. This factory bridges the two worlds.
 *
 * Adding a new worker means:
 *   1. Give the worker an `@AssistedInject` constructor + `@AssistedFactory` interface.
 *   2. Add the factory to this class's constructor.
 *   3. Add one new `when` arm below.
 *
 * The factory is registered on the `Application` via [android.app.Application] implementing
 * `androidx.work.Configuration.Provider`. See `CatalogApp` in :app.
 */
@Singleton
class CatalogWorkerFactory @Inject constructor(
    private val syncFavoriteFactory: SyncFavoriteWorker.Factory,
    private val reconcileFactory: ReconcileFavoritesWorker.Factory
) : WorkerFactory() {

    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters
    ): ListenableWorker? = when (workerClassName) {
        SyncFavoriteWorker::class.java.name -> syncFavoriteFactory.create(appContext, workerParameters)
        ReconcileFavoritesWorker::class.java.name -> reconcileFactory.create(appContext, workerParameters)
        else -> null  // WorkManager falls back to default factory for unknown classes
    }
}
