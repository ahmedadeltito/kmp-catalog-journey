package com.ahmedadeltito.catalog.domain.model

/**
 * A domain-level composition of a [Product] with the current user's favorite state.
 *
 * ### Why not put `isFavorite` on [Product] directly?
 *
 * `Product` is a facts-about-the-catalog model. `isFavorite` is a fact-about-this-user.
 * Different lifecycles (catalog rotates when the merchant updates products; favorites flip
 * when the user taps a heart), different sources of truth (product cache vs. favorites
 * cache), different mutation rates. Embedding one on the other would couple both caches and
 * force full list rewrites for every heart tap.
 *
 * `ProductListItem` is the *combined view* — created at the ViewModel by combining the two
 * reactive streams. The domain provides the shape so every feature (list, favorites, search)
 * speaks the same language when talking about "a product plus its favorite state".
 */
data class ProductListItem(
    val product: Product,
    val isFavorite: Boolean
)
