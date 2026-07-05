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

// ---- Suffix-based module taxonomy (Week 3A) --------------------------------
//
// Rules the layout enforces:
//   * -api  → contract, pure Kotlin. Zero framework imports. Anyone can depend.
//   * -impl → concrete adapter for one -api. Only :kernel is allowed to depend on it.
//   * feature-* → end-user UI. Depends on -api modules + :ui-common, never on -impl.
//   * :kernel → the ONE place -impl modules get wired. Every new feature grows this file —
//     that's the pain that Week 3B's Dagger multibindings fix.
//   * :app → thin shell (Application, Activity, nav). Depends on :kernel + :feature-*.
//
include(":app")

include(":kernel")
include(":ui-common")

include(":feature-list")
include(":feature-detail")
include(":feature-search")

include(":catalog-api")
include(":catalog-impl")

include(":network-api")
include(":network-impl")

include(":testing")
