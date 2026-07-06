package com.ahmedadeltito.catalog.storage.api

import com.ahmedadeltito.catalog.domain.model.ProductId
import kotlinx.coroutines.flow.Flow

/**
 * The reactive cart cache — one row per product in the user's cart with a quantity.
 *
 * ### Why cart is a separate cache, not "yet another favorites"
 *
 * Favorites is a set — a product is either favorited or not. Cart is a **multi-set with
 * quantities**: a user can have two of the same product, and the price total depends on
 * the count. That's why the port surfaces [CartLine] (product + quantity) rather than
 * `Set<ProductId>`.
 *
 * ### Why this lives in storage-api, not in a Cart-owned module
 *
 * The suffix taxonomy calls for one storage plugin for all on-device persistence. Cart
 * writes flow through the same Room database as products and favorites so that a single
 * DB open, a single migration path, and a single "clear all app data" flow can service
 * the whole catalog. The Cart _feature_ never sees `RoomCartCache`; it sees the
 * [CartCache] port on `StorageComponent`.
 *
 * ### Optimistic writes and offline behavior
 *
 * Cart is intentionally **local-only for now**. There's no `SyncState`, no worker pushing
 * to the server. Adding items to the cart is a purely local operation. In a real app you'd
 * add server-side cart state and reuse the same pending/synced dance favorites uses; that
 * would be a natural Week 6+ extension.
 */
interface CartCache {

    /**
     * Emits the current cart (may be empty), then re-emits on every mutation. Consumers
     * (Cart screen + a bottom-nav badge) collect this to render live counts.
     */
    fun observeLines(): Flow<List<CartLine>>

    /**
     * Snapshot read. Prefer [observeLines] for anything UI-facing.
     */
    suspend fun snapshot(): List<CartLine>

    /**
     * Increase the quantity of [productId] by [delta] (default 1). Creates a new line if
     * the product isn't in the cart yet. Removes the line entirely if the resulting
     * quantity is <= 0 — "increment by -1 on a quantity-1 line" is how the UI removes the
     * last unit.
     */
    suspend fun increment(productId: ProductId, delta: Int = 1)

    /**
     * Explicitly set the quantity of [productId]. If [quantity] is <= 0, removes the line.
     * Used by the quantity stepper on the Cart screen.
     */
    suspend fun setQuantity(productId: ProductId, quantity: Int)

    /**
     * Remove [productId] from the cart entirely.
     */
    suspend fun remove(productId: ProductId)

    /**
     * Wipe the cart. Used on checkout and (eventually) on sign-out.
     */
    suspend fun clear()
}

/**
 * One line in the cart — a product identity plus how many of it the user wants.
 *
 * Deliberately just [ProductId] + [quantity]; the display name, price, and image are
 * looked up from [com.ahmedadeltito.catalog.storage.api.ProductCache] at read time via the
 * cross-feature `ProductLookupPort`. Denormalising them into the cart would mean the cart
 * shows stale prices when the catalog updates — the entire point of the Week 4 reactive
 * cache is that the UI reads live data.
 */
data class CartLine(
    val productId: ProductId,
    val quantity: Int
)
