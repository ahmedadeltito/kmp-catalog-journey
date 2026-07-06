pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "kmp-catalog-journey"

// ---- Suffix-based module taxonomy (Week 3A + 3B + Week 5) ------------------
//
// Rules the layout enforces:
//   * -api      → contract, pure Kotlin. Zero framework imports. Anyone can depend.
//   * -impl     → concrete adapter for one -api. Zero Dagger annotations as of Week 5.
//   * -plugin   → Dagger @Module + KernelPlugin object. Bridges -impl into the graph.
//   * -toggles  → feature-flag contracts (Week 3B).
//   * feature-* → end-user UI. Depends on -api modules + :ui-common + :di-core.
//   * :di-core  → Dagger scope + annotations + KernelPlugin contract.
//   * :kernel   → the ONE place plugins get composed via an @Component.
//   * :app      → thin shell (Application, Activity, nav). Depends on :kernel + :feature-*.
//
include(":app")

include(":kernel")
include(":ui-common")
include(":di-core")
include(":plugin-api")
include(":shared-api")

include(":feature-list")
include(":feature-list-plugin")
include(":feature-detail")
include(":feature-search")
include(":feature-search-plugin")
include(":feature-favorites")
include(":feature-favorites-plugin")
include(":feature-cart")
include(":feature-cart-plugin")

include(":catalog-api")
include(":catalog-impl")
include(":catalog-plugin")

include(":network-api")
include(":network-impl")
include(":network-plugin")

include(":storage-api")
include(":storage-impl")
include(":storage-plugin")

include(":toggles-api")
include(":toggles-impl")
include(":toggles-plugin")

include(":analytics-api")
include(":analytics-plugin")

include(":deep-links-api")
include(":deep-links-plugin")

include(":testing")
