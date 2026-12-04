package com.ahmedadeltito.catalog.toggles.impl

/**
 * Wrapper around the raw overrides map so Dagger has an unambiguous type to bind. Injecting a
 * plain `Map<String, Any?>` would collide with Dagger's `@IntoMap` multibinding machinery —
 * wrapping in a dedicated type sidesteps that entirely.
 *
 * `@BindsInstance` in `AppComponent.Builder` accepts a [ToggleOverrides] instance at build
 * time; :app populates it from BuildConfig which reads from local.properties.
 */
data class ToggleOverrides(val values: Map<String, Any?>) {
    companion object {
        val Empty: ToggleOverrides = ToggleOverrides(emptyMap())
    }
}
