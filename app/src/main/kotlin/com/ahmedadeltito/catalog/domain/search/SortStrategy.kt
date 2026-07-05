package com.ahmedadeltito.catalog.domain.search

import com.ahmedadeltito.catalog.domain.model.Product

/**
 * Strategy pattern — one interface, several interchangeable implementations, each encapsulating a
 * different way to order results.
 *
 * The ViewModel holds the *currently active* strategy, the use case just delegates. Adding a new
 * order (e.g. "Newest first", "Distance from me") is a new class, no `when` branch to grow, no
 * `if (sortId == 3)` to add.
 *
 * `id` is a stable String we persist / send over intents — never call `enum.ordinal`, and never
 * pattern-match on the class name.
 */
interface SortStrategy {

    val id: String
    val displayName: String

    fun apply(products: List<Product>): List<Product>

    companion object {
        /** The strategies the app currently ships, in the order they're shown to the user. */
        val ALL: List<SortStrategy> = listOf(ByRelevance, ByPriceAsc, ByRatingDesc)

        val Default: SortStrategy get() = ByRelevance

        fun byId(id: String): SortStrategy = ALL.firstOrNull { it.id == id } ?: Default
    }
}

/**
 * Preserves the order the repository returned. Named "Relevance" because for a real search
 * backend this is the server-scored order — for restdb it's insertion order, which is close
 * enough for course purposes.
 */
data object ByRelevance : SortStrategy {
    override val id: String = "relevance"
    override val displayName: String = "Relevance"
    override fun apply(products: List<Product>): List<Product> = products
}

/**
 * Ascending by `priceCents`. Tie-break by name so results are deterministic (important for
 * snapshot tests we introduce in Week 9).
 */
data object ByPriceAsc : SortStrategy {
    override val id: String = "price-asc"
    override val displayName: String = "Price: low to high"
    override fun apply(products: List<Product>): List<Product> =
        products.sortedWith(compareBy({ it.priceCents }, { it.name.lowercase() }))
}

/**
 * Descending by `rating`. Tie-break by name ascending.
 */
data object ByRatingDesc : SortStrategy {
    override val id: String = "rating-desc"
    override val displayName: String = "Top rated"
    override fun apply(products: List<Product>): List<Product> =
        products.sortedWith(compareByDescending<Product> { it.rating }.thenBy { it.name.lowercase() })
}
