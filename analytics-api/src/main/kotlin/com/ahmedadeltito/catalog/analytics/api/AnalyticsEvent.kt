package com.ahmedadeltito.catalog.analytics.api

/**
 * The neutral wire format for analytics events. Every feature that wants to record an
 * event constructs an [AnalyticsEvent] instance and hands it to [AnalyticsSink.log].
 *
 * ### Why a sealed hierarchy instead of `Event(name, properties)`
 *
 * A stringly-typed `Event(name = "ProductViewed", properties = mapOf("id" to "123"))`
 * shape works but pushes all the schema knowledge into the caller. If someone types
 * "product_viewed" instead of "ProductViewed" on the next call site, the analytics
 * dashboard silently grows a duplicate event.
 *
 * The sealed hierarchy makes each event a typed data class:
 *   * The name comes from the class — no strings to typo.
 *   * The payload is the constructor — no maps, no unchecked casts, no missing fields.
 *   * The compiler tells you when a new sink needs to handle a new event.
 *
 * ### Extending
 *
 * A new feature adds a new subclass here (or, more commonly, a nested sealed hierarchy
 * scoped to that feature — e.g. `CatalogEvent.ProductViewed`, `CartEvent.LineAdded`).
 * Sink implementations that don't recognise the event just fall through — nothing forces
 * every sink to handle every event.
 */
sealed interface AnalyticsEvent {

    /** Screen entered — powers funnel metrics. */
    data class ScreenViewed(val screen: String) : AnalyticsEvent

    /** User tapped on a product tile / detail button. */
    data class ProductViewed(val productId: String) : AnalyticsEvent

    /** Search executed (for query analytics + zero-result tracking). */
    data class SearchExecuted(val query: String, val resultCount: Int) : AnalyticsEvent

    /** User favorited or un-favorited. */
    data class FavoriteToggled(val productId: String, val nowFavorited: Boolean) : AnalyticsEvent

    /** Cart mutation — added or removed a line item. */
    data class CartLineChanged(val productId: String, val newQuantity: Int) : AnalyticsEvent
}
