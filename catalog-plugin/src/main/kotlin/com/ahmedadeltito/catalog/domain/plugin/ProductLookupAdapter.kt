package com.ahmedadeltito.catalog.domain.plugin

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.shared.ProductDisplayInfo
import com.ahmedadeltito.catalog.shared.ProductLookupPort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Adapter that implements the cross-feature [ProductLookupPort] using the catalog's own
 * repository.
 *
 * ### Where the arrow points
 *
 * Cart depends on [ProductLookupPort] (in `:shared-api`). This adapter — living in
 * `:catalog-plugin` — is what wires the port to the real catalog repository. The direction
 * is:
 *
 * ```
 *   :feature-cart  ─►  :shared-api  ◄─  :catalog-plugin
 * ```
 *
 * Neither `:feature-cart` nor `:shared-api` knows that a `ProductRepository` exists. Only
 * the plugin — the composition-root-adjacent module — bridges the two worlds.
 *
 * ### Why an adapter instead of just using [ProductRepositoryPort]
 *
 * Cart doesn't need the catalog's whole model. It needs the id, the name, the price, the
 * image — that's it. `Product` in the domain model carries category, rating, stock count,
 * description; all irrelevant to cart. Projecting to [ProductDisplayInfo] here means:
 *
 *   * Cart doesn't have transitive access to catalog's domain surface. Adding a new field
 *     to `Product` doesn't ripple into cart.
 *   * If the display info for cart ever needs to *diverge* from the catalog domain (say, a
 *     "was $X, now $Y" comparison price), the projection is the place to compute it —
 *     without polluting the catalog model with a cart concern.
 *
 * ### Why observations, not one-shot lookups
 *
 * The upstream cache (`ProductCache` in `:storage-impl`) is reactive. When the next refresh
 * pulls updated prices, this adapter re-emits, cart re-collects, and the running total on
 * the Cart screen updates automatically. That's the Week 4 offline-first design paying its
 * dividend in a cross-feature scenario.
 */
class ProductLookupAdapter(
    private val productRepository: ProductRepositoryPort
) : ProductLookupPort {

    override fun observeById(id: String): Flow<ProductDisplayInfo?> =
        productRepository.observeProduct(ProductId(id))
            .map { it?.toDisplayInfo() }
            .distinctUntilChanged()

    override fun observeByIds(ids: List<String>): Flow<Map<String, ProductDisplayInfo?>> =
        productRepository.observeProducts()
            .map { catalog ->
                val byId: Map<String, Product> = catalog.associateBy { it.id.value }
                ids.associateWith { id -> byId[id]?.toDisplayInfo() }
            }
            .distinctUntilChanged()

    private fun Product.toDisplayInfo(): ProductDisplayInfo = ProductDisplayInfo(
        id = id.value,
        name = name,
        priceCents = priceCents.toInt(),
        currency = currency,
        imageUrl = imageUrl
    )
}
