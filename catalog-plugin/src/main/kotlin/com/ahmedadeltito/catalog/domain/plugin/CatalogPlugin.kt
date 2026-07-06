package com.ahmedadeltito.catalog.domain.plugin

import com.ahmedadeltito.catalog.plugin.api.KernelPlugin
import com.ahmedadeltito.catalog.domain.CatalogComponent

/**
 * The [KernelPlugin] entry-point for the catalog capability.
 *
 * Unlike the leaf plugins (network, toggles, storage), the catalog plugin is a "composed"
 * plugin — it needs a bundle of sibling plugin components to boot ([CatalogDependencies]).
 * That's the essence of the plugin architecture at scale: each plugin declares what it
 * needs, the kernel wires the graph, and adding a new capability doesn't touch the
 * existing plugins.
 *
 * ### Why no Dagger-free build path here
 *
 * Unlike [com.ahmedadeltito.catalog.network.plugin.NetworkPlugin], this plugin does not
 * expose a hand-built `getComponent` path. The catalog use cases are constructed via
 * `@Provides` methods in [CatalogModule] because building the retry-decorator chain and
 * the favorites path by hand would duplicate 15 lines of wiring for a scenario we don't
 * currently need (tests use fakes for the individual ports, not the full component).
 *
 * If a downstream module ever needs the Dagger-free path, this method can be filled in
 * without touching the primary Dagger integration.
 */
object CatalogPlugin : KernelPlugin<CatalogDependencies, CatalogComponent> {

    override fun getComponent(dependency: CatalogDependencies): CatalogComponent {
        throw UnsupportedOperationException(
            "CatalogPlugin.getComponent is intentionally not implemented — build the catalog " +
                "component via Dagger's CatalogModule inside AppComponent instead. See KDoc."
        )
    }
}
