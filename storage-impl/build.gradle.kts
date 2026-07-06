// :storage-impl — Room-backed implementations of the cache ports (Week 5).
//
// This is the ONE module in the codebase allowed to import androidx.room.*. Every other
// module talks to storage through :storage-api's ports.
//
// Week 5 refactor: `StorageModule` moved to :storage-plugin; this module is now Dagger-free.
// It still needs Room + KSP for the DAO code generation, but the wiring layer (Dagger
// `@Module`, `@Provides`) lives one module up.
//
// Android library (not pure Kotlin) because Room requires the Android runtime. Week 6's KMP
// migration adds a sibling `:storage-impl-kmp` backed by SQLDelight for commonMain; this
// module stays as the Android-native adapter.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ahmedadeltito.catalog.storage.impl"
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

    // Room ships a couple of generated schema files. Turn on schema export so migrations
    // in later weeks can diff against a checked-in schema.
    ksp {
        arg("room.schemaLocation", "$projectDir/schemas")
    }
}

dependencies {
    api(project(":storage-api"))                // implements ProductCache + FavoriteCache + CartCache
    implementation(project(":catalog-api"))     // maps to/from domain models

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(project(":testing"))         // ProductCacheContract + FavoriteCacheContract
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}
