package com.ahmedadeltito.catalog.ui.cart

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.shared.ProductDisplayInfo

/**
 * The Cart feature's domain-level snapshot of the cart at a single point in time. What the
 * ViewModel receives from [CartRepositoryPort.observeCart].
 *
 * Two derived fields — [totalCents] and [totalItemCount] — pre-compute the totals so the
 * ViewModel doesn't have to sum on every recomposition. The repository has all the info
 * anyway (it did the product lookup), so computing here is free.
 *
 * The `currency` is taken from the first line's product. Multi-currency carts are out of
 * scope for the course; a real app would either normalise (convert everything to the
 * user's preferred currency at add-to-cart time) or block multi-currency carts.
 */
data class CartSnapshot(
    val rows: List<CartRow>,
    val totalCents: Long,
    val totalItemCount: Int,
    val currency: String?
) {
    companion object {
        val Empty = CartSnapshot(
            rows = emptyList(),
            totalCents = 0L,
            totalItemCount = 0,
            currency = null
        )
    }
}

/**
 * One cart line joined with the product display info. If [product] is `null`, the product
 * has vanished from the catalog since the user added it — the UI shows a "no longer
 * available" placeholder with a remove button.
 */
data class CartRow(
    val productId: ProductId,
    val quantity: Int,
    val product: ProductDisplayInfo?,
    /** Pre-computed line total (unit price × quantity) — cents. `0` when the product is orphaned. */
    val lineTotalCents: Long
)
