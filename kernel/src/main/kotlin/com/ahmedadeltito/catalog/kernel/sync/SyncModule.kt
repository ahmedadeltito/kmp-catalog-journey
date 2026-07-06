package com.ahmedadeltito.catalog.kernel.sync

import com.ahmedadeltito.catalog.domain.port.SyncScheduler
import dagger.Binds
import dagger.Module
import javax.inject.Singleton

/**
 * Dagger wiring for the background-sync layer.
 *
 * Just binds the [SyncScheduler] port to the WorkManager-backed implementation. The
 * `CatalogWorkerFactory` and the worker `@AssistedFactory`s are picked up automatically by
 * Dagger — no explicit `@Binds` needed.
 */
@Module
interface SyncModule {

    @Binds
    @Singleton
    fun bindSyncScheduler(impl: WorkManagerSyncScheduler): SyncScheduler
}
