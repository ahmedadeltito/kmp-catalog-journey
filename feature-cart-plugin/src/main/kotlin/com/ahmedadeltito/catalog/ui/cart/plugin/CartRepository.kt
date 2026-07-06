package com.ahmedadeltito.catalog.ui.cart.plugin

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.shared.ProductLookupPort
import com.ahmedadeltito.catalog.storage.api.CartCache
import com.ahmedadeltito.catalog.storage.api.CartLine
import com.ahmedadeltito.catalog.ui.cart.CartRepositoryPort
import com.ahmedadeltito.catalog.ui.cart.CartRow
import com.ahmedadeltito.catalog.ui.cart.CartSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * The Cart feature's cross-feature adapter: bridges [CartCache] (from `:storage-api`) and
 * [ProductLookupPort] (from `:shared-api`) into the feature-owned [CartRepositoryPort].
 *
 * ### Why this class lives in the plugin, not the feature
 *
 * The Cart feature's rule is "know about ports, not adapters". `CartCache` and
 * `ProductLookupPort` are both ports, but weaving them together into a `Flow<CartSnapshot>`
 * with a running total is the *adapter* job — and it needs to know about both. Putting
 * this class in `:feature-cart` would drag `:storage-api` into the feature module's
 * classpath just so the impl could import `CartCache`. Keeping it here means:
 *
 *   * `:feature-cart` depends only on `:shared-api` + `:catalog-api` (for `ProductId`).
 *   * `:feature-cart-plugin` is the "wiring + adapters" module — the seam where the two
 *     infrastructure ports meet the feature's domain port.
 *
 * ### The reactive join
 *
 * `cache.observeLines()` gives us `Flow<List<CartLine>>` — plain `productId + quantity`
 * pairs. For each emission we ask [ProductLookupPort] for the display info of every line's
 * product; that's itself a `Flow<Map<String, ProductDisplayInfo?>>`, so we use
 * `flatMapLatest` — new cart snapshots supersede in-flight lookups.
 *
 * If a product went missing from the catalog (stock retired), the map returns `null` for
 * that id. The adapter still emits a `CartRow(product = null)` with a `lineTotalCents = 0`
 * so the UI can render an "unavailable" placeholder rather than silently dropping the line.
 *
 * ### `distinctUntilChanged`
 *
 * Room can re-emit identical snapshots when unrelated rows change (e.g., adding a favorite
 * doesn't affect cart, but Room may still fire an over-broad invalidation). Deduplicating
 * here keeps the UI's `stateIn` well-behaved.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CartRepository(
    private val cache: CartCache,
    private val productLookup: ProductLookupPort
) : CartRepositoryPort {

    override fun observeCart(): Flow<CartSnapshot> =
        cache.observeLines()
            .flatMapLatest { lines ->
                if (lines.isEmpty()) {
                    // No cart lines? Skip the lookup entirely.
                    flowOf(CartSnapshot.Empty)
                } else {
                    productLookup
                        .observeByIds(ids = lines.map { it.productId.value })
                        .map { productsById -> buildSnapshot(lines = lines, products = productsById) }
                }
            }
            .distinctUntilChanged()

    override suspend fun addToCart(productId: ProductId, delta: Int) {
        cache.increment(productId = productId, delta = delta)
    }

    override suspend fun setQuantity(productId: ProductId, quantity: Int) {
        cache.setQuantity(productId = productId, quantity = quantity)
    }

    override suspend fun remove(productId: ProductId) {
        cache.remove(productId = productId)
    }

    override suspend fun clear() {
        cache.clear()
    }

    private fun buildSnapshot(
        lines: List<CartLine>,
        products: Map<String, com.ahmedadeltito.catalog.shared.ProductDisplayInfo?>
    ): CartSnapshot {
        val rows = lines.map { line ->
            val product = products[line.productId.value]
            val lineTotal = product?.let { it.priceCents.toLong() * line.quantity } ?: 0L
            CartRow(
                productId = line.productId,
                quantity = line.quantity,
                product = product,
                lineTotalCents = lineTotal
            )
        }
        val totalCents = rows.sumOf { it.lineTotalCents }
        val totalItemCount = rows.sumOf { it.quantity }
        val currency = rows.firstNotNullOfOrNull { it.product?.currency }
        return CartSnapshot(
            rows = rows,
            totalCents = totalCents,
            totalItemCount = totalItemCount,
            currency = currency
        )
    }
}
