import java.util.Properties

// :app — the Android application shell. Deliberately thin now that Week 3A has moved the
// composition root into :kernel and every feature into its own module. What lives here:
//   * `Application` subclass + `MainActivity`
//   * Top-level `NavHost` that wires routes to `feature-*` screens
//   * BuildConfig for restdb credentials and toggle overrides from `local.properties`
//   * Launcher icon + `app_name` string
//
// Week 3B: no new production code, but this module now consumes :kernel's Dagger
// [AppComponent] and its `toggles-impl.ToggleOverrides` instead of Week 3A's `KernelContainer`.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
}

// Load local.properties to read restdb credentials + toggle overrides without hardcoding them
// in Git. The `restdb.*` values are required for the app to talk to a backend at runtime;
// `toggle.*` values are optional overrides that fall back to `Toggle.defaultValue`.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val restdbBaseUrl: String = localProps.getProperty("restdb.baseUrl") ?: "https://example-catalog.restdb.io/rest/"
val restdbApiKey: String = localProps.getProperty("restdb.apiKey") ?: ""

// Week 3B demo toggle: flipping this in `local.properties` and reinstalling swaps the
// decorator chain in `CatalogModule` between Retrying(Logging(Real)) and Logging(Real).
// Default matches `CatalogToggles.NetworkRetryEnabled.defaultValue = true`.
val toggleNetworkRetry: Boolean = localProps.getProperty("toggle.networkRetryEnabled")?.toBoolean() ?: true

android {
    namespace = "com.ahmedadeltito.catalog"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.ahmedadeltito.catalog"
        minSdk = 26
        targetSdk = 34
        versionCode = 6
        versionName = "0.6.0-week5"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Surface restdb creds as BuildConfig constants — read at runtime, never checked in.
        buildConfigField("String", "RESTDB_BASE_URL", "\"$restdbBaseUrl\"")
        buildConfigField("String", "RESTDB_API_KEY", "\"$restdbApiKey\"")

        // Toggle overrides. CatalogApp reads these when building `ToggleOverrides`.
        buildConfigField("boolean", "TOGGLE_NETWORK_RETRY_ENABLED", toggleNetworkRetry.toString())
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // ---- Kernel + features -----------------------------------------------------------------
    // :app talks to :kernel for the DI graph and to :feature-* for the screens it renders.
    // Notably, :app has NO dependency on :catalog-impl / :network-impl — that isolation is
    // the whole point of Week 3A + carried through 3B.
    implementation(project(":kernel"))
    implementation(project(":feature-list"))
    implementation(project(":feature-detail"))
    implementation(project(":feature-search"))
    implementation(project(":feature-favorites"))
    implementation(project(":feature-cart"))
    implementation(project(":ui-common"))
    implementation(project(":catalog-api"))       // ProductId in the nav args
    implementation(project(":shared-api"))        // observe cart count for the nav badge

    // Toggles + network config: :app builds the runtime values for @BindsInstance.
    implementation(project(":toggles-api"))
    implementation(project(":toggles-impl"))
    implementation(project(":network-api"))

    // Cross-cutting plugin APIs: :app wires MainActivity to the deep-link dispatcher and
    // reads a debug analytics sink for the "recent events" overlay.
    implementation(project(":analytics-api"))
    implementation(project(":deep-links-api"))

    // ---- Android runtime -------------------------------------------------------------------
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)

    // Compose — via BOM
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Unit tests — :app itself has almost nothing to test now (the container is a kernel concern),
    // but we keep the dependencies wired for future smoke tests.
    testImplementation(project(":testing"))
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}
