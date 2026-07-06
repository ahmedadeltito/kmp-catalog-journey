package com.ahmedadeltito.catalog.ui.cart

import com.ahmedadeltito.catalog.domain.model.ProductId
import kotlinx.coroutines.flow.Flow

/**
 * The Cart feature's outbound port — the driven adapter shape it needs to persist and
 * retrieve cart lines.
 *
 * ### Why the port lives inside `:feature-cart`
 *
 * Cart is the only consumer of this port. Putting it in a shared module (`:shared-api`)
 * would suggest other features can also depend on it — they can't, and shouldn't. Keeping
 * the port with the feature is the honest arrangement: "these are the shapes this feature
 * needs from the outside world".
 *
 * The **adapter** that implements this port lives in `:feature-cart-plugin`, which is
 * where the impl is allowed to see `:storage-api`'s `CartCache` and (optionally) the
 * catalog's `ProductLookupPort` from `:shared-api`. The feature-cart module itself remains
 * ignorant of Room, storage, or any external contract beyond this port.
 *
 * ### Why not just inject `CartCache` directly
 *
 * `CartCache` is a storage-shaped port (talks about entities, snapshots, and the like).
 * `CartRepositoryPort` is a domain-shaped port (talks about cart lines with resolved
 * display info, running totals, etc.). Wrapping the two is what lets the feature ask
 * business questions ("what's my cart total?") without descending into storage details.
 */
interface CartRepositoryPort {

    /**
     * Emits the current cart with every line already joined against the catalog's product
     * data. If a product goes missing from the catalog (stock retired), the corresponding
     * [CartRow.product] is `null` so the UI can render a "product no longer available"
     * placeholder without dropping the line.
     */
    fun observeCart(): Flow<CartSnapshot>

    /** Increase [productId]'s quantity by [delta]. Creates the line if needed. */
    suspend fun addToCart(productId: ProductId, delta: Int = 1)

    /** Set [productId]'s quantity to [quantity]. Removes the line if <= 0. */
    suspend fun setQuantity(productId: ProductId, quantity: Int)

    /** Remove [productId] from the cart entirely. */
    suspend fun remove(productId: ProductId)

    /** Wipe the cart — checkout, sign-out, etc. */
    suspend fun clear()
}
