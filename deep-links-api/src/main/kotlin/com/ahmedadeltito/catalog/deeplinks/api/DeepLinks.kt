package com.ahmedadeltito.catalog.deeplinks.api

/**
 * The per-feature deep-link handler. Every feature that has a URL representation contributes
 * one to Dagger's `@IntoMap<String, DeepLinkHandler>` keyed by URL path (e.g. `"product"`,
 * `"favorites"`).
 *
 * ### Why one handler per feature
 *
 * Adding a new deep-link-navigable screen is a strictly additive change: create a
 * [DeepLinkHandler], `@IntoMap`-bind it in the feature's `-plugin`, and it's registered.
 * The dispatcher — [DeepLinkDispatcher] — reads the map and delegates to the right handler
 * per incoming URI. The dispatcher itself doesn't know what routes exist; it just walks
 * the map. That's the plugin pattern at its purest.
 */
interface DeepLinkHandler {

    /**
     * Attempt to build a route from the incoming URI. Returns a [DeepLinkResult] if the
     * URI matches this handler's schema, or `null` if it doesn't (the dispatcher will
     * fall through to the next handler / the default).
     */
    fun handle(uri: DeepLinkUri): DeepLinkResult?
}

/**
 * Parsed representation of a deep-link URI. Splitting the URI upstream keeps the handlers
 * from having to reimplement `Uri.getQueryParameter()` — and lets tests avoid Android's
 * `android.net.Uri` entirely.
 */
data class DeepLinkUri(
    /** First path segment. `catalog://product/abc123?ref=push` → `"product"`. */
    val path: String,
    /** Remaining path segments after `path`. `catalog://product/abc123` → `["abc123"]`. */
    val segments: List<String>,
    /** Query params, if any. */
    val query: Map<String, String> = emptyMap()
)

/**
 * The dispatcher's answer for an incoming URI. [Handled] carries an app-navigation
 * intent describing where to route; [Unhandled] signals a fallback to the launcher/home.
 */
sealed interface DeepLinkResult {

    /**
     * Route the app to [route] (a screen key the top-level `NavHost` knows about). The
     * [args] are opaque strings the destination screen unpacks (e.g. a `productId`).
     */
    data class Handled(val route: String, val args: Map<String, String> = emptyMap()) :
        DeepLinkResult

    /** Nothing matched; caller should route to home. */
    data object Unhandled : DeepLinkResult
}

/**
 * The fan-in dispatcher — MainActivity's one-liner: `dispatcher.dispatch(uri)`.
 *
 * Implementations walk their registered [DeepLinkHandler] map (`@IntoMap<String,
 * DeepLinkHandler>`) and return the first non-null result. Order across handlers doesn't
 * matter for well-designed URI schemas (each path is owned by exactly one feature).
 */
interface DeepLinkDispatcher {
    fun dispatch(uri: DeepLinkUri): DeepLinkResult
}
