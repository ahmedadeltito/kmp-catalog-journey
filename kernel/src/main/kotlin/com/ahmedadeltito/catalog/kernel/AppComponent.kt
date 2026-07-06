package com.ahmedadeltito.catalog.kernel

import android.content.Context
import com.ahmedadeltito.catalog.data.di.CatalogModule
import com.ahmedadeltito.catalog.di.core.AppViewModelFactory
import com.ahmedadeltito.catalog.domain.port.SyncScheduler
import com.ahmedadeltito.catalog.kernel.sync.CatalogWorkerFactory
import com.ahmedadeltito.catalog.kernel.sync.SyncModule
import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.network.impl.NetworkModule
import com.ahmedadeltito.catalog.storage.impl.StorageModule
import com.ahmedadeltito.catalog.toggles.impl.ToggleOverrides
import com.ahmedadeltito.catalog.toggles.impl.TogglesModule
import com.ahmedadeltito.catalog.ui.detail.ProductDetailViewModel
import com.ahmedadeltito.catalog.ui.favorites.di.FavoritesFeatureModule
import com.ahmedadeltito.catalog.ui.list.di.ListFeatureModule
import com.ahmedadeltito.catalog.ui.search.di.SearchFeatureModule
import dagger.BindsInstance
import dagger.Component
import javax.inject.Singleton

/**
 * The one Dagger `@Component` in the app. Every `-impl` module and every feature module lists
 * its Dagger module here — and that's the ENTIRE plugin registration story for this branch.
 *
 * Adding a new feature is:
 *   1. Create `:feature-xxx` with its VM, screen, and an `XxxFeatureModule` that binds the VM
 *      via `@IntoMap @ViewModelKey(...)`.
 *   2. Add `implementation(project(":feature-xxx"))` to `:kernel/build.gradle.kts`.
 *   3. Add `XxxFeatureModule::class` to the [modules] list below.
 *
 * That's it. No new factory method in this file. No new switch case in `AppViewModelFactory`.
 * The `AppViewModelFactory` iterates the shared multibinding map without caring which VMs are
 * in it — that's the payoff of `@IntoMap` over Week 3A's hand-written factory methods.
 *
 * ### Why exactly these modules
 *
 *   * [NetworkModule] — binds `ServiceFactory` to Retrofit.
 *   * [CatalogModule] — builds the `Retrying(Logging(Real))` decorator chain and the
 *     favorites path (Week 4).
 *   * [StorageModule] — wires the Room database, DAOs, and the [ProductCache] +
 *     [FavoriteCache] ports (Week 4).
 *   * [SyncModule] — binds [SyncScheduler] to the WorkManager-backed implementation (Week 4).
 *   * [LoggingModule] — binds `LogSink` to the Android-backed implementation. This is the seam
 *     that keeps :catalog-impl free of `android.util.Log`.
 *   * [TogglesModule] — binds `Toggles` to `InMemoryToggles`. Overrides come via `@BindsInstance`.
 *   * `*FeatureModule`s — one per screen, each contributes its VM to the multibinding map.
 *     Detail is deliberately NOT here — its VM uses `@AssistedInject` and is exposed via
 *     [productDetailViewModelFactory] below.
 *
 * ### Runtime inputs via `@BindsInstance`
 *
 *   * [Context] — required by Room (DB open) and WorkManager (enqueue). Kernel is the ONE
 *     place Android imports meet the DI graph; wired-in via the `Application` at composition
 *     root.
 *   * [HttpClientConfig] — restdb credentials from BuildConfig.
 *   * [ToggleOverrides] — feature-flag overrides sourced from BuildConfig / a future remote.
 */
@Singleton
@Component(
    modules = [
        NetworkModule::class,
        CatalogModule::class,
        StorageModule::class,
        SyncModule::class,
        LoggingModule::class,
        TogglesModule::class,
        ListFeatureModule::class,
        SearchFeatureModule::class,
        FavoritesFeatureModule::class
    ]
)
interface AppComponent {

    /** The one ViewModel factory the whole app uses. */
    fun viewModelFactory(): AppViewModelFactory

    /** Assisted factory for the detail VM (runtime productId comes from the nav back stack). */
    fun productDetailViewModelFactory(): ProductDetailViewModel.Factory

    /**
     * WorkManager wants a [androidx.work.WorkerFactory] to build workers with injected
     * dependencies. `CatalogApp` reads this and hands it to `Configuration.Provider`.
     */
    fun workerFactory(): CatalogWorkerFactory

    /**
     * The scheduler is exposed so `CatalogApp` can fire `scheduleReconcileAll()` on cold
     * start — the "flush anything that was pending from a previous session" pass.
     */
    fun syncScheduler(): SyncScheduler

    /**
     * Component factory — the composition root builds the graph with a concrete
     * [Context] (`ApplicationContext`), [HttpClientConfig], and [ToggleOverrides].
     */
    @Component.Factory
    interface Factory {
        fun create(
            @BindsInstance context: Context,
            @BindsInstance config: HttpClientConfig,
            @BindsInstance overrides: ToggleOverrides
        ): AppComponent
    }
}
