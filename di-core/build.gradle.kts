// :di-core — small shared DI vocabulary used by every module that participates in Dagger.
// Owns the scope annotation, the @MapKey used for VM multibindings, and the generic
// AppViewModelFactory that reads Dagger's Map<Class, Provider<VM>> and hands VMs to
// Compose's `viewModel()`.
//
// Deliberately Android-shaped because it references androidx.lifecycle.ViewModel — every
// consumer already lives in Compose-land so this doesn't cost them anything extra.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.ahmedadeltito.catalog.di.core"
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
    api(libs.androidx.lifecycle.viewmodel.compose)
    api(libs.dagger.core)
    api(libs.javax.inject)

    testImplementation(libs.junit)
    testImplementation(libs.truth)
}
