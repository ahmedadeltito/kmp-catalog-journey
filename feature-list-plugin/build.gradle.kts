// :feature-list-plugin — Dagger wiring for the list feature (Week 5 refactor).
//
// Holds ListFeatureModule + (from later in Week 5) analytics/deep-link contributions.
// Depends on :feature-list to reference ProductListViewModel::class in the `@Binds`.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ahmedadeltito.catalog.feature.list.plugin"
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
    api(project(":feature-list"))
    api(project(":di-core"))

    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)
}
