// :feature-cart-plugin — Dagger wiring for Cart (Week 5) + cross-feature adapter.
//
// This module holds:
//   * CartFeatureModule — @IntoMap<Class<VM>, VM> for CartViewModel (standard feature plugin).
//   * CartRepository impl — the cross-feature adapter that wraps CartCache (from
//     :storage-api) and ProductLookupPort (from :shared-api) and exposes them via the
//     feature-owned CartRepositoryPort. This is the "adapter lives in the plugin, port
//     lives in the feature" pattern from Hexagonal & Plugin Architecture §5.4.
//   * CartDeepLinkHandler — @IntoMap<String, DeepLinkHandler> for "cart://cart".
//   * A Cart-specific debug analytics sink example (optional).
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ahmedadeltito.catalog.feature.cart.plugin"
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
    api(project(":feature-cart"))
    api(project(":di-core"))
    api(project(":shared-api"))
    api(project(":deep-links-api"))
    implementation(project(":deep-links-plugin"))   // @DeepLinkPathKey MapKey

    implementation(project(":catalog-api"))         // ProductId in the deep-link handler
    implementation(project(":storage-api"))         // CartCache — the adapter target
    implementation(project(":analytics-api"))

    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
}
