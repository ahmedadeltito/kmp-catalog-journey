package com.ahmedadeltito.catalog.ui.nav

/**
 * Central place for route strings. Kept internal to the ui layer so navigation isn't spread as
 * magic strings across the codebase.
 *
 * Week 5 additions:
 *   * `CART` — the Cart bottom-nav tab.
 *
 * The deep-link handlers in each feature-plugin reference these routes indirectly (the
 * DeepLinkDispatcher hands back a route string that the top-level NavHost consumes).
 */
object Destinations {
    const val LIST = "list"
    const val SEARCH = "search"
    const val FAVORITES = "favorites"
    const val CART = "cart"

    private const val DETAIL_BASE = "detail"
    const val DETAIL_ARG_ID = "productId"
    const val DETAIL_ROUTE = "$DETAIL_BASE/{$DETAIL_ARG_ID}"

    fun detailRoute(id: String): String = "$DETAIL_BASE/$id"

    /** Routes that appear in the bottom navigation. Detail is intentionally not in here. */
    val BOTTOM_BAR_ROUTES: Set<String> = setOf(LIST, SEARCH, FAVORITES, CART)
}
