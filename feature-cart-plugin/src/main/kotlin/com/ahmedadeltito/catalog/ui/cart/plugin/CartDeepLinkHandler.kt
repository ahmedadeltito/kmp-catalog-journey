package com.ahmedadeltito.catalog.ui.cart.plugin

import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkHandler
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkResult
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkUri
import javax.inject.Inject

/**
 * Handles deep links of shape `catalog://cart` (or `https://.../cart` when the app manifest
 * eventually gets HTTPS intent filters). Simple case — no arguments, one route.
 *
 * ### The plugin pattern in action
 *
 * This handler is `@IntoMap @DeepLinkPathKey("cart")`-registered in [CartFeatureModule].
 * The `:deep-links-plugin` dispatcher walks its `Map<String, DeepLinkHandler>` and delegates
 * — it doesn't know cart exists, doesn't need to. If the Cart feature is removed from the
 * app in a future release, this handler simply isn't in the map and the URI falls through
 * to `DeepLinkResult.Unhandled`. No central registry to prune.
 */
class CartDeepLinkHandler @Inject constructor() : DeepLinkHandler {

    override fun handle(uri: DeepLinkUri): DeepLinkResult? {
        if (uri.path != "cart") return null
        return DeepLinkResult.Handled(route = ROUTE_CART)
    }

    companion object {
        /** The nav route the top-level NavHost knows. */
        const val ROUTE_CART = "cart"
    }
}
