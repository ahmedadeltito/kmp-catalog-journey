// :kernel — the composition root. The ONE place plugin modules get composed via an
// @Component.
//
// Week 5 refactor: no more direct dependencies on `-impl` modules. Instead, the kernel
// includes each capability's `-plugin` sibling. The `-plugin` modules pull in the `-impl`
// classes and construct them; the kernel just lists which plugins to compose.
//
// Adding a new capability post-Week 5:
//   1. Create :xxx-api, :xxx-impl, :xxx-plugin
//   2. Add `implementation(project(":xxx-plugin"))` here
//   3. Add XxxModule::class to AppComponent's modules list
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ahmedadeltito.catalog.kernel"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    // Contracts — public API for downstream modules.
    api(project(":catalog-api"))
    api(project(":di-core"))                        // AppViewModelFactory + KernelPlugin
    api(project(":toggles-api"))                    // CatalogToggles surface for :app
    api(project(":shared-api"))                     // cross-feature ports (ProductLookupPort)
    api(project(":network-api"))                    // HttpClientConfig for :app to build
    api(project(":analytics-api"))                  // AnalyticsEvent + AnalyticsSink for :app
    api(project(":deep-links-api"))                 // DeepLinkDispatcher for MainActivity

    // Kernel needs -impl types on classpath because it declares:
    //   * @BindsInstance ToggleOverrides in AppComponent.Factory
    //   * FavoriteSyncGateway (from :catalog-impl) used by SyncFavoriteWorker
    //   * Injected caches used by ReconcileFavoritesWorker (needs storage-impl classes)
    implementation(project(":catalog-impl"))
    implementation(project(":storage-impl"))
    implementation(project(":toggles-impl"))

    // Plugin modules — the Week 5 composition root shape.
    implementation(project(":network-plugin"))
    implementation(project(":toggles-plugin"))
    implementation(project(":storage-plugin"))
    implementation(project(":catalog-plugin"))

    // Feature plugins — one per screen, contributing VM bindings via @IntoMap.
    implementation(project(":feature-list-plugin"))
    implementation(project(":feature-search-plugin"))
    implementation(project(":feature-favorites-plugin"))
    implementation(project(":feature-cart-plugin"))
    // Detail has no plugin because its VM uses @AssistedInject — the factory is exposed
    // directly from AppComponent (see AppComponent.productDetailViewModelFactory).
    implementation(project(":feature-detail"))

    // Cross-cutting plugins (Week 5).
    implementation(project(":analytics-plugin"))
    implementation(project(":deep-links-plugin"))

    // Feature classes needed for factory exposure (ProductDetailViewModel.Factory).
    implementation(project(":feature-list"))
    implementation(project(":feature-search"))
    implementation(project(":feature-favorites"))
    implementation(project(":feature-cart"))

    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    // WorkManager (Week 4) — SyncFavoriteWorker + WorkerFactory + Configuration live here.
    api(libs.androidx.work.runtime)

    // Dagger — the @Component lives here.
    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)
}
