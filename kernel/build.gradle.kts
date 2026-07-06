// :kernel — the composition root. THE ONE PLACE `-impl` modules are allowed to be depended on.
// Every feature ViewModel factory is built here from concrete dependencies; features themselves
// never see :catalog-impl or :network-impl.
//
// The observation this branch wants students to make: notice how every new feature grows this
// build file (a new impl or feature dependency) AND grows KernelContainer (a new factory). That
// coupling is the pain Week 3B's Dagger multibindings fix — features register themselves into a
// map and :kernel stops caring about them individually.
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
    api(project(":di-core"))                       // AppViewModelFactory + @ViewModelKey are surfaced from AppComponent

    // Toggles: contract exposed so :app can read CatalogToggles when building overrides.
    api(project(":toggles-api"))

    // The one place `-impl` modules get wired.
    implementation(project(":catalog-impl"))
    implementation(project(":network-api"))
    implementation(project(":network-impl"))
    implementation(project(":storage-api"))
    implementation(project(":storage-impl"))
    implementation(project(":toggles-impl"))

    // Features — for their VM types + DI modules.
    implementation(project(":feature-list"))
    implementation(project(":feature-detail"))
    implementation(project(":feature-search"))
    implementation(project(":feature-favorites"))

    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    // WorkManager (Week 4) — SyncFavoriteWorker + WorkerFactory + Configuration live here.
    api(libs.androidx.work.runtime)

    // Dagger — the @Component lives here.
    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)
}
