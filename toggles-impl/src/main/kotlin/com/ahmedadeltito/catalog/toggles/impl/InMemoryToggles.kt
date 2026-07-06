package com.ahmedadeltito.catalog.toggles.impl

import com.ahmedadeltito.catalog.toggles.api.Toggle
import com.ahmedadeltito.catalog.toggles.api.Toggles

/**
 * The dev/default implementation. Overrides are provided as a `Map<String, Any?>` at
 * construction time — in this app, [TogglesModule] populates them from `BuildConfig`
 * values which themselves come from `local.properties`.
 *
 * The class is deliberately dumb: it takes a snapshot at construction. That means:
 *   * The DI graph is deterministic — everything wired at boot sees the same values.
 *   * Toggle values can't drift under a running app (no threading concerns).
 *   * A future remote-backed implementation would live in a separate class that fetches on
 *     start-up, then snapshots into this same shape.
 */
class InMemoryToggles(
    private val overrides: Map<String, Any?> = emptyMap()
) : Toggles {

    @Suppress("UNCHECKED_CAST")
    override fun <T> get(toggle: Toggle<T>): T {
        val override = overrides[toggle.key] ?: return toggle.defaultValue

        // Runtime type-check via the default value's class. JVM generics are erased, so an
        // unchecked `override as T` would silently return a wrong-typed value and blow up at
        // some random caller later. Comparing against `toggle.defaultValue::class` catches
        // config bugs at the point of read instead. If the check fails we fall back to the
        // default and log — safer for prod than a hard crash on a background thread.
        val expectedClass = toggle.defaultValue?.let { it::class }
        if (expectedClass != null && !expectedClass.isInstance(override)) {
            System.err.println(
                "Toggle '${toggle.key}' override is ${override::class.simpleName} but " +
                    "expected ${expectedClass.simpleName}. Falling back to default."
            )
            return toggle.defaultValue
        }
        return override as T
    }
}
