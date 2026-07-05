package com.ahmedadeltito.catalog.ui.nav

/**
 * Central place for route strings. Kept internal to the ui layer so navigation isn't spread as
 * magic strings across the codebase.
 */
object Destinations {
    const val LIST = "list"

    private const val DETAIL_BASE = "detail"
    const val DETAIL_ARG_ID = "productId"
    const val DETAIL_ROUTE = "$DETAIL_BASE/{$DETAIL_ARG_ID}"

    fun detailRoute(id: String): String = "$DETAIL_BASE/$id"
}
