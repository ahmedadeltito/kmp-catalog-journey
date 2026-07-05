// :ui-common — the design-system layer for every feature module.
// Theme colours, typography, the ProductImage composable, layout helpers. Anything a
// feature would otherwise copy-paste ends up here.
//
// Deliberately does NOT depend on :catalog-impl. Only :catalog-api for the small handful of
// domain types the shared composables need to render.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "com.ahmedadeltito.catalog.ui.common"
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
    api(project(":catalog-api"))

    // BOM is `api` because every consumer of this module also lives in Compose-land and needs
    // the versions aligned. Marking it `implementation` would force each feature module to
    // re-declare the BOM. Same reasoning for the Compose UI + Material3 artifacts.
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)

    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    api(libs.coil.compose)
}
