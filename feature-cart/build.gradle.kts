// :feature-cart — Cart screen (Week 5). Depends on the cross-feature port `ProductLookupPort`
// from :shared-api to render line items, NOT on :catalog-impl (or even :catalog-api's
// Product model).
//
// The Cart feature owns its own domain-shaped repository port (`CartRepositoryPort`) whose
// adapter is implemented over in :feature-cart-plugin (which depends on :storage-api's
// CartCache and the ProductLookupPort adapter registered by :catalog-plugin).
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ahmedadeltito.catalog.feature.cart"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
    }

    buildFeatures {
        compose = true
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
    // Only shared-api — Cart doesn't couple to :catalog-api's whole domain surface. It uses
    // the tiny ProductDisplayInfo projection from ProductLookupPort.
    api(project(":shared-api"))
    implementation(project(":catalog-api"))     // ProductId only, for nav args + intents
    implementation(project(":ui-common"))
    implementation(project(":di-core"))
    implementation(project(":analytics-api"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)

    testImplementation(project(":testing"))
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
}
