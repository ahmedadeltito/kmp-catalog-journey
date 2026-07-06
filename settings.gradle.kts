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

// ---- Suffix-based module taxonomy (Week 3A + 3B) ---------------------------
//
// Rules the layout enforces:
//   * -api      → contract, pure Kotlin. Zero framework imports. Anyone can depend.
//   * -impl     → concrete adapter for one -api. Only :kernel is allowed to depend on it.
//   * -toggles  → feature-flag contracts (Week 3B).
//   * feature-* → end-user UI. Depends on -api modules + :ui-common + :di-core.
//   * :di-core  → Dagger scope + annotations shared by every module that participates in DI.
//   * :kernel   → the ONE place -impl modules get wired via an @Component.
//   * :app      → thin shell (Application, Activity, nav). Depends on :kernel + :feature-*.
//
include(":app")

include(":kernel")
include(":ui-common")
include(":di-core")

include(":feature-list")
include(":feature-detail")
include(":feature-search")
include(":feature-favorites")

include(":catalog-api")
include(":catalog-impl")

include(":network-api")
include(":network-impl")

include(":storage-api")
include(":storage-impl")

include(":toggles-api")
include(":toggles-impl")

include(":testing")
