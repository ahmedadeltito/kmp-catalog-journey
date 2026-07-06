package com.ahmedadeltito.catalog.domain.plugin

import com.ahmedadeltito.catalog.network.api.NetworkComponent
import com.ahmedadeltito.catalog.storage.api.StorageComponent
import com.ahmedadeltito.catalog.toggles.api.TogglesComponent

/**
 * What the catalog plugin needs from the host to boot: three sibling plugin components.
 *
 * Lives in `:catalog-plugin` (not `:catalog-api`) on purpose — this interface references
 * three other `-api` modules, which would be a "one -api depending on another -api"
 * violation of the suffix taxonomy. Fan-in belongs at the plugin layer, where
 * cross-plugin composition is legitimate.
 *
 * ### Why bundle the components rather than the individual ports
 *
 * We could have the catalog module take `ServiceFactory`, `ProductCache`, `FavoriteCache`,
 * `Toggles` directly. That was the Week 3B/4 shape. Bundling them into their owning
 * components has two payoffs:
 *
 *   1. **Stable dependency surface** — if `:storage-api` grows a new port (say, a
 *      `MetricsCache` for offline analytics), the catalog plugin doesn't need a new
 *      constructor argument; the [StorageComponent] just gains a new property and
 *      consumers opt in.
 *   2. **Explicit fan-in map** — reading [CatalogDependencies] tells you the entire
 *      dependency graph the catalog plugin sits on top of. You don't have to walk N
 *      individual ports to reconstruct the picture.
 */
interface CatalogDependencies {

    val networkComponent: NetworkComponent

    val storageComponent: StorageComponent

    val togglesComponent: TogglesComponent
}
