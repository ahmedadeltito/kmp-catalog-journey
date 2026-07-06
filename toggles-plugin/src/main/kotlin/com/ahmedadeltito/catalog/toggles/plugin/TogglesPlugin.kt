package com.ahmedadeltito.catalog.toggles.plugin

import com.ahmedadeltito.catalog.plugin.api.KernelPlugin
import com.ahmedadeltito.catalog.toggles.api.Toggles
import com.ahmedadeltito.catalog.toggles.api.TogglesComponent
import com.ahmedadeltito.catalog.toggles.api.TogglesDependencies
import com.ahmedadeltito.catalog.toggles.impl.InMemoryToggles

/**
 * The [KernelPlugin] declaration for the toggles capability. See [TogglesModule] for the
 * Dagger wiring; this object states the "needs X, gives back Y" contract at the type level
 * and provides a Dagger-free construction path (used by tests and previews).
 */
object TogglesPlugin : KernelPlugin<TogglesDependencies, TogglesComponent> {

    @Volatile private var component: TogglesComponent? = null

    override fun getComponent(dependency: TogglesDependencies): TogglesComponent =
        component ?: synchronized(this) {
            component ?: createComponent(dependency.overrides).also { component = it }
        }

    private fun createComponent(overrides: Map<String, Any?>): TogglesComponent {
        val toggles: Toggles = InMemoryToggles(overrides)
        return object : TogglesComponent {
            override val toggles: Toggles = toggles
        }
    }
}
