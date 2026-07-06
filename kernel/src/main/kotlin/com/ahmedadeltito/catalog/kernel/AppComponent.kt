package com.ahmedadeltito.catalog.kernel

import android.content.Context
import com.ahmedadeltito.catalog.analytics.plugin.AnalyticsModule
import com.ahmedadeltito.catalog.deeplinks.plugin.DeepLinksModule
import com.ahmedadeltito.catalog.di.core.AppViewModelFactory
import com.ahmedadeltito.catalog.domain.plugin.CatalogModule
import com.ahmedadeltito.catalog.domain.port.SyncScheduler
import com.ahmedadeltito.catalog.kernel.sync.CatalogWorkerFactory
import com.ahmedadeltito.catalog.kernel.sync.SyncModule
import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.network.plugin.NetworkModule
import com.ahmedadeltito.catalog.storage.plugin.StorageModule
import com.ahmedadeltito.catalog.toggles.impl.ToggleOverrides
import com.ahmedadeltito.catalog.toggles.plugin.TogglesModule
import com.ahmedadeltito.catalog.ui.cart.plugin.CartFeatureModule
import com.ahmedadeltito.catalog.ui.detail.ProductDetailViewModel
import com.ahmedadeltito.catalog.ui.favorites.plugin.FavoritesFeatureModule
import com.ahmedadeltito.catalog.ui.list.plugin.ListFeatureModule
import com.ahmedadeltito.catalog.ui.search.plugin.SearchFeatureModule
import dagger.BindsInstance
import dagger.Component
import javax.inject.Singleton

/**
 * The one Dagger `@Component` in the app. Composes every plugin module into one graph.
 *
 * ### Week 5 shape
 *
 * Every capability now ships as a `-plugin` module holding its Dagger `@Module`. The kernel
 * lists those plugin modules — network-plugin, toggles-plugin, storage-plugin, catalog-plugin,
 * plus one feature-*-plugin per screen and the cross-cutting analytics + deep-links plugins.
 *
 * Adding a new library is:
 *   1. Create `:xxx-api`, `:xxx-impl` (pure adapter, no Dagger), `:xxx-plugin`.
 *   2. Add `implementation(project(":xxx-plugin"))` to `:kernel/build.gradle.kts`.
 *   3. Add `XxxModule::class` to the [modules] list below.
 *
 * Adding a new feature is:
 *   1. Create `:feature-xxx` (UI + VM + state).
 *   2. Create `:feature-xxx-plugin` with `XxxFeatureModule` binding the VM into the shared
 *      `@IntoMap` `Map<Class<out ViewModel>, Provider<ViewModel>>`.
 *   3. Add both to `:kernel/build.gradle.kts` and add `XxxFeatureModule::class` here.
 *
 * No new factory method appears in this file for either. The `AppViewModelFactory` iterates
 * the shared multibinding map without caring which VMs are in it — that's the payoff of
 * `@IntoMap` over Week 3A's hand-written factory methods.
 *
 * ### Why exactly these modules
 *
 * **Plugin modules (built via the Week 5 `-plugin` extraction):**
 *   * [NetworkModule] — provides `ServiceFactory` + `NetworkComponent`.
 *   * [StorageModule] — provides the Room database, DAOs, and `ProductCache` /
 *     `FavoriteCache` / `CartCache` + `StorageComponent`.
 *   * [TogglesModule] — provides `Toggles` + `TogglesComponent`.
 *   * [CatalogModule] — builds the `Retrying(Logging(Real))` decorator chain, the favorites
 *     path, the use cases, and provides `CatalogComponent`.
 *
 * **Feature plugins:**
 *   * [ListFeatureModule] / [SearchFeatureModule] / [FavoritesFeatureModule] /
 *     [CartFeatureModule] — each `@IntoMap`s its VM into the shared multibinding.
 *   * Detail uses `@AssistedInject` and is exposed via [productDetailViewModelFactory].
 *
 * **Cross-cutting plugins (Week 5):**
 *   * [AnalyticsModule] — collects `@IntoSet AnalyticsSink` contributions from every
 *     feature plugin and exposes them as a fan-out `AnalyticsSink`.
 *   * [DeepLinksModule] — collects `@IntoMap<String, DeepLinkHandler>` contributions and
 *     exposes a `DeepLinkDispatcher`.
 *
 * **App-level infra:**
 *   * [SyncModule] — binds `SyncScheduler` to the WorkManager-backed implementation.
 *   * [LoggingModule] — binds `LogSink` to the Android-backed implementation. This is the
 *     seam that keeps :catalog-impl free of `android.util.Log`.
 *
 * ### Runtime inputs via `@BindsInstance`
 *
 *   * [Context] — required by Room (DB open) and WorkManager (enqueue).
 *   * [HttpClientConfig] — restdb credentials from BuildConfig.
 *   * [ToggleOverrides] — feature-flag overrides sourced from BuildConfig / a future remote.
 */
@Singleton
@Component(
    modules = [
        NetworkModule::class,
        StorageModule::class,
        TogglesModule::class,
        CatalogModule::class,
        SyncModule::class,
        LoggingModule::class,
        AnalyticsModule::class,
        DeepLinksModule::class,
        ListFeatureModule::class,
        SearchFeatureModule::class,
        FavoritesFeatureModule::class,
        CartFeatureModule::class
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
     * The fan-out analytics sink — MainActivity can inspect it, tests can substitute it,
     * and the app hands it to features that want to record events at composition root time.
     */
    fun analyticsSink(): com.ahmedadeltito.catalog.analytics.api.AnalyticsSink

    /**
     * The deep-link dispatcher — MainActivity feeds `Intent.data` into this and receives
     * a `DeepLinkResult` telling it where to navigate.
     */
    fun deepLinkDispatcher(): com.ahmedadeltito.catalog.deeplinks.api.DeepLinkDispatcher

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
