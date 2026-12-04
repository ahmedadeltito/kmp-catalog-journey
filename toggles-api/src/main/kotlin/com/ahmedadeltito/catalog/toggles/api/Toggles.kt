package com.ahmedadeltito.catalog.toggles.api

/**
 * The one place anywhere in the app that reads a feature flag. Injected into DI modules and
 * (occasionally) into use cases; never injected directly into UI code — presentation layers
 * observe results, they don't reason about flags.
 *
 * The API is deliberately synchronous. Flags are cached in-memory after boot, and any
 * remote-backed implementation must snapshot values at construction time to keep DI graph
 * building deterministic.
 */
interface Toggles {
    /**
     * Returns the current value of [toggle]. Guaranteed non-null; falls back to
     * [Toggle.defaultValue] when no override exists.
     */
    fun <T> get(toggle: Toggle<T>): T
}

/** Convenience predicate for the boolean-toggle case, which is 90% of usages. */
fun Toggles.isEnabled(toggle: Toggle<Boolean>): Boolean = get(toggle)
