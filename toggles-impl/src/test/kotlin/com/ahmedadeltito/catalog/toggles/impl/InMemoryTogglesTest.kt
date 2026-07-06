package com.ahmedadeltito.catalog.toggles.impl

import com.ahmedadeltito.catalog.toggles.api.Toggle
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class InMemoryTogglesTest {

    private val booleanToggle = Toggle(
        key = "network_retry_enabled",
        defaultValue = true,
        description = "test toggle"
    )
    private val intToggle = Toggle(
        key = "max_retry_attempts",
        defaultValue = 3,
        description = "test int toggle"
    )

    @Test
    fun `returns default when no override is present`() {
        val toggles = InMemoryToggles(overrides = emptyMap())

        assertThat(toggles.get(booleanToggle)).isTrue()
        assertThat(toggles.get(intToggle)).isEqualTo(3)
    }

    @Test
    fun `returns override value when present`() {
        val toggles = InMemoryToggles(
            overrides = mapOf(
                booleanToggle.key to false,
                intToggle.key to 7
            )
        )

        assertThat(toggles.get(booleanToggle)).isFalse()
        assertThat(toggles.get(intToggle)).isEqualTo(7)
    }

    @Test
    fun `overrides for unrelated keys are ignored`() {
        val toggles = InMemoryToggles(
            overrides = mapOf("some_unrelated_key" to true)
        )

        assertThat(toggles.get(booleanToggle)).isEqualTo(booleanToggle.defaultValue)
    }

    @Test
    fun `override with wrong type falls back to default`() {
        // An override saying "true" as a String is a config bug. We fall back to the default
        // (safe for prod) and log to stderr (visible in dev). See InMemoryToggles for why we
        // don't hard-crash — a runtime type mismatch on a background thread is a nasty way
        // to lose an app.
        val toggles = InMemoryToggles(overrides = mapOf(booleanToggle.key to "true"))

        assertThat(toggles.get(booleanToggle)).isEqualTo(booleanToggle.defaultValue)
    }
}
