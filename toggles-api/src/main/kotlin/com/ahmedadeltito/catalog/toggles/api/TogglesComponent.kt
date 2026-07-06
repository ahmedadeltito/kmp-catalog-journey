package com.ahmedadeltito.catalog.toggles.api

/**
 * What the toggles plugin exposes to the rest of the app: one property, one job.
 *
 * The component wrapper is there for consistency (`kernel.togglesComponent.toggles`
 * reads the same way as `kernel.catalogComponent.observeProductList`) and to leave room
 * for future additions — a runtime `refresh()`, a `Flow<Map<String, Any?>>` for reactive
 * overrides, and so on — without changing the injection sites downstream.
 */
interface TogglesComponent {

    /** The single [Toggles] instance. Wired to `InMemoryToggles` for now. */
    val toggles: Toggles
}

/**
 * What the toggles plugin needs from the host to boot: the override map.
 *
 * Overrides are the environment-specific bit — `:app` reads them from BuildConfig which itself
 * reads them from `local.properties`. Passing them through [TogglesDependencies] rather than
 * `@BindsInstance` keeps the toggles plugin self-contained and swappable (a remote-toggles
 * plugin could ignore the initial map and fetch on start-up).
 */
interface TogglesDependencies {

    /** Snapshot of override values keyed by [Toggle.key]. Missing keys fall back to defaults. */
    val overrides: Map<String, Any?>
}
