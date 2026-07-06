// :storage-plugin — Dagger wiring for the storage plugin (Week 5 refactor).
//
// Holds StorageModule + StoragePlugin. Depends on :storage-impl to construct concrete
// caches, and on :storage-api for the port interfaces + StorageComponent.
//
// Android library because StorageModule calls Room.databaseBuilder(context, ...), which
// requires the Android runtime.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.ahmedadeltito.catalog.storage.plugin"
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
    api(project(":storage-api"))
    api(project(":plugin-api"))
    implementation(project(":storage-impl"))

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)

    implementation(libs.dagger.core)
    implementation(libs.javax.inject)
    ksp(libs.dagger.compiler)
}
