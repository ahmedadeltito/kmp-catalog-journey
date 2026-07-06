package com.ahmedadeltito.catalog.shared

import kotlinx.coroutines.flow.Flow

/**
 * The **cross-feature port** cart uses to look up product display data by id.
 *
 * ### Why this exists — and why here, in `:shared-api`
 *
 * Cart needs to render "Nike Zoom Pegasus · $89.99 · [image]" for a line item. That data
 * lives in the catalog's `ProductRepository`, which is inside the catalog module. The
 * naive fix — `implementation(project(":catalog-api"))` in cart — would work but ties the
 * cart module to the catalog module's whole domain surface: every `Product`, `SearchQuery`,
 * `SortStrategy`, and use case becomes part of cart's transitive API.
 *
 * The cleaner fix is a **cross-feature port** (Hexagonal & Plugin Architecture doc §4.3):
 * cart declares the tiny slice of catalog data it needs — one lookup function — as an
 * interface. Catalog provides an adapter that implements it. Neither module knows about
 * the other's ViewModels, screens, or internal types.
 *
 * ### Why it lives in `:shared-api` and not `:catalog-api` or `:feature-cart`
 *
 *   * Not `:catalog-api` — that would still leak catalog details into cart's classpath.
 *   * Not `:feature-cart` — putting it there would make cart the "owner", and any future
 *     feature that also wants product lookup would have to depend on cart.
 *   * `:shared-api` is neutral ground. It has zero dependencies on other feature/library
 *     modules. Both sides of the arrow (`:feature-cart` and `:catalog-plugin`) depend on
 *     it as an outbound leaf.
 *
 * ### The dependency arrow
 *
 * ```
 *   :feature-cart  ─────► :shared-api ◄─────  :catalog-plugin
 *     (uses port)                                (implements adapter)
 * ```
 *
 * Compile-time: cart doesn't know catalog. Run-time: catalog-plugin provides the adapter
 * that fulfills the port, wired via Dagger. This is the plugin architecture's payoff for
 * feature-to-feature communication.
 */
interface ProductLookupPort {

    /**
     * Look up display info for a single product by id. Returns `null` if the product isn't
     * in the catalog cache — which for the cart means the user's item is orphaned (they
     * favorited/added it before the catalog dropped it). Cart handles that by grey-boxing
     * the line and letting the user remove it.
     *
     * Reactive because the underlying cache is reactive: if the product's price changes on
     * the server and the next refresh pulls it down, the cart total updates automatically.
     */
    fun observeById(id: String): Flow<ProductDisplayInfo?>

    /**
     * Look up display info for many products at once. The `null` slots are for orphaned ids —
     * cart may want to render a placeholder rather than filtering them out silently.
     *
     * Reactive: every re-emission of the underlying cache re-emits here.
     */
    fun observeByIds(ids: List<String>): Flow<Map<String, ProductDisplayInfo?>>
}

/**
 * The minimal slice of a product cart needs. Deliberately *not* [com.ahmedadeltito.catalog.domain.model.Product] —
 * that class has category, stock state, rating, etc. that are irrelevant here. Slimming
 * the projection down means catalog can add new fields without cart caring.
 */
data class ProductDisplayInfo(
    val id: String,
    val name: String,
    val priceCents: Int,
    val currency: String,
    val imageUrl: String?
)
