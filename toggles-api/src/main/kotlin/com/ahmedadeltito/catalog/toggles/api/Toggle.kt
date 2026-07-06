package com.ahmedadeltito.catalog.toggles.api

/**
 * A typed feature-flag descriptor. Toggles are static definitions — instances of [Toggle] are
 * defined once and looked up by identity, not string keys, so a typo becomes a compile error
 * instead of a silent "flag doesn't exist, defaults win" bug.
 *
 * Genericised on `T` so a toggle can be:
 *   * `Toggle<Boolean>` for on/off flags (the common case),
 *   * `Toggle<Int>` for tunables (e.g. `MaxRetryAttempts`),
 *   * `Toggle<String>` for A/B variants (e.g. `SearchVariant`).
 *
 * The [defaultValue] is what [Toggles] returns when no backend has an override — critical for
 * offline behaviour and for the moment a new toggle ships before the backend registry knows
 * about it.
 */
data class Toggle<T>(
    val key: String,
    val defaultValue: T,
    val description: String
) {
    init {
        require(key.isNotBlank()) { "Toggle key must not be blank" }
        require(key.matches(TOGGLE_KEY_REGEX)) {
            "Toggle key '$key' must be lower_snake_case (matches $TOGGLE_KEY_REGEX)"
        }
    }

    companion object {
        // Enforcing a naming convention here catches copy-paste mistakes early. Every toggle
        // in the codebase should share a common shape when it hits a remote backend.
        internal val TOGGLE_KEY_REGEX = Regex("^[a-z][a-z0-9_]*$")
    }
}
