package com.ahmedadeltito.catalog.domain.model

/**
 * State pattern applied to product availability.
 *
 * Instead of scattering `if (product.inStock)` and `if (product.stockCount ?: 0 < 5)` across
 * the UI, we compute the answer **once** and pass a sealed `StockState` to the screen. Adding a
 * new variant (e.g. `Preorder`, `Discontinued`, `Waitlist`) is a new class plus a new branch in
 * whoever renders it — the compiler tells you where to touch.
 *
 * The Week 2 slide deck's key point: the state carries the *data it needs* (LowStock knows
 * `remaining`) and drives its own visible behaviour (each state maps to a distinct CTA). The
 * screen becomes a `when (state)` dispatcher, not a tangle of predicates.
 */
sealed interface StockState {

    /** Comfortable inventory. Standard "Add to Cart". */
    data object InStock : StockState

    /** Available but scarce. Prompts urgency — CTA reads "Add to Cart — Only $remaining left". */
    data class LowStock(val remaining: Int) : StockState {
        init {
            require(remaining > 0) { "LowStock.remaining must be > 0, was $remaining" }
        }
    }

    /** Not available. Primary CTA becomes "Notify Me" instead of "Add to Cart". */
    data object OutOfStock : StockState

    companion object {
        /** Threshold at or below which a positive [Product.stockCount] triggers [LowStock]. */
        const val LOW_STOCK_THRESHOLD: Int = 5

        /**
         * Derive [StockState] from a [Product]. Order of checks matters:
         *  1. If the product carries an explicit `stockCount`, honour it (zero → out, low → low,
         *     otherwise in stock).
         *  2. Otherwise fall back to the boolean `inStock` flag.
         *
         * This lets restdb data evolve — start with just `inStock`, add a `stockCount` column
         * later, no code changes needed at the call sites.
         */
        fun from(product: Product): StockState {
            val count = product.stockCount
            return when {
                count == null -> if (product.inStock) InStock else OutOfStock
                count <= 0 -> OutOfStock
                count <= LOW_STOCK_THRESHOLD -> LowStock(remaining = count)
                else -> InStock
            }
        }
    }
}
