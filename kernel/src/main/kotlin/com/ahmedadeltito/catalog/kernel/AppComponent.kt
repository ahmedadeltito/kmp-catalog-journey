package com.ahmedadeltito.catalog.kernel

import com.ahmedadeltito.catalog.data.di.CatalogModule
import com.ahmedadeltito.catalog.di.core.AppViewModelFactory
import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.network.impl.NetworkModule
import com.ahmedadeltito.catalog.toggles.impl.ToggleOverrides
import com.ahmedadeltito.catalog.toggles.impl.TogglesModule
import com.ahmedadeltito.catalog.ui.detail.ProductDetailViewModel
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
 *  * [NetworkModule] — binds `ServiceFactory` to Retrofit. The concrete config
 *    ([HttpClientConfig]) is a runtime value ([Factory.create] `@BindsInstance`), so it's not
 *    a `@Provides` inside any module.
 *  * [CatalogModule] — builds the `Retrying(Logging(Real))` decorator chain via @Qualifier'd
 *    layers. Reads `CatalogToggles.NetworkRetryEnabled` at graph-construction time to decide
 *    whether to include the retry decorator at all.
 *  * [LoggingModule] — binds `LogSink` to the Android-backed implementation. This is the seam
 *    that keeps :catalog-impl free of `android.util.Log`.
 *  * [TogglesModule] — binds `Toggles` to `InMemoryToggles`. The overrides are supplied via
 *    another `@BindsInstance` on [Factory.create].
 *  * `*FeatureModule`s — one per screen, each contributes its VM to the multibinding map.
 *    Detail is deliberately NOT here — its VM uses `@AssistedInject` and is exposed via
 *    [productDetailViewModelFactory] below.
 *
 * ### Scoping
 *
 * `@Singleton` here means "one instance per AppComponent" — for the app's lifetime. Every
 * `@Provides` in every module uses `@Singleton` too. Later weeks can introduce
 * `@FeatureScope` on subcomponents for per-feature caches, but at Week 3B one scope is
 * enough — the pain hasn't arrived yet.
 */
@Singleton
@Component(
    modules = [
        NetworkModule::class,
        CatalogModule::class,
        LoggingModule::class,
        TogglesModule::class,
        ListFeatureModule::class,
        SearchFeatureModule::class
    ]
)
interface AppComponent {

    /**
     * The one ViewModel factory the whole app uses. Reads Dagger's map of
     * `Class<out ViewModel>` → `Provider<ViewModel>` and hands VMs to Compose's `viewModel()`.
     */
    fun viewModelFactory(): AppViewModelFactory

    /**
     * Assisted factory for the detail VM — the productId is a runtime arg (comes from the
     * nav back stack), so it can't live in the shared multibinding map. Every VM that needs
     * runtime state follows this same pattern.
     */
    fun productDetailViewModelFactory(): ProductDetailViewModel.Factory

    /**
     * Component factory — the composition root builds the graph with a concrete
     * [HttpClientConfig] (from BuildConfig at app start) and [ToggleOverrides] (from local
     * BuildConfig fields today; a remote registry in Week 4+).
     *
     * `@BindsInstance` is Dagger's mechanism for injecting runtime values into the graph
     * without a `@Provides` method — the value flows straight from the caller into whoever
     * `@Inject`s the type.
     */
    @Component.Factory
    interface Factory {
        fun create(
            @BindsInstance config: HttpClientConfig,
            @BindsInstance overrides: ToggleOverrides
        ): AppComponent
    }
}
