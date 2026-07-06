package com.ahmedadeltito.catalog.deeplinks.plugin

import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkHandler
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkResult
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkUri
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * The dispatcher is a two-line lookup, but the contract it enforces is the whole point of
 * the plugin pattern:
 *
 *   * O(1) routing keyed by URI path.
 *   * Unknown paths return [DeepLinkResult.Unhandled] instead of throwing — callers can
 *     fall back to the launcher/home safely.
 *   * A handler returning `null` (path matched, deeper schema didn't) also produces
 *     [DeepLinkResult.Unhandled] — the dispatcher normalises the null into the sealed
 *     type so callers only ever branch on the sealed result.
 *   * An empty handler map means the dispatcher never routes — useful for stripped-down
 *     builds.
 */
class MapBackedDeepLinkDispatcherTest {

    private val productUri = DeepLinkUri(
        path = "product",
        segments = listOf("abc123"),
        query = mapOf("ref" to "push")
    )
    private val cartUri = DeepLinkUri(path = "cart", segments = emptyList())

    @Test
    fun `routes to the handler registered for the URI path`() {
        val productHandler = FakeHandler { DeepLinkResult.Handled(route = "detail/abc123") }
        val cartHandler = FakeHandler { DeepLinkResult.Handled(route = "cart") }
        val dispatcher = MapBackedDeepLinkDispatcher(
            handlers = mapOf("product" to productHandler, "cart" to cartHandler)
        )

        val result = dispatcher.dispatch(productUri)

        assertThat(result).isEqualTo(DeepLinkResult.Handled(route = "detail/abc123"))
        assertThat(productHandler.lastUri).isEqualTo(productUri)
        assertThat(cartHandler.callCount).isEqualTo(0)
    }

    @Test
    fun `returns Unhandled when no handler matches the URI path`() {
        val dispatcher = MapBackedDeepLinkDispatcher(
            handlers = mapOf("product" to FakeHandler { DeepLinkResult.Handled(route = "x") })
        )

        val result = dispatcher.dispatch(cartUri)

        assertThat(result).isEqualTo(DeepLinkResult.Unhandled)
    }

    @Test
    fun `treats a handler returning null as Unhandled`() {
        val dispatcher = MapBackedDeepLinkDispatcher(
            handlers = mapOf("product" to FakeHandler { null })
        )

        val result = dispatcher.dispatch(productUri)

        assertThat(result).isEqualTo(DeepLinkResult.Unhandled)
    }

    @Test
    fun `empty handler map returns Unhandled for every URI`() {
        val dispatcher = MapBackedDeepLinkDispatcher(handlers = emptyMap())

        assertThat(dispatcher.dispatch(productUri)).isEqualTo(DeepLinkResult.Unhandled)
        assertThat(dispatcher.dispatch(cartUri)).isEqualTo(DeepLinkResult.Unhandled)
    }

    private class FakeHandler(
        private val block: (DeepLinkUri) -> DeepLinkResult?
    ) : DeepLinkHandler {
        var callCount = 0
            private set
        var lastUri: DeepLinkUri? = null
            private set

        override fun handle(uri: DeepLinkUri): DeepLinkResult? {
            callCount++
            lastUri = uri
            return block(uri)
        }
    }
}
