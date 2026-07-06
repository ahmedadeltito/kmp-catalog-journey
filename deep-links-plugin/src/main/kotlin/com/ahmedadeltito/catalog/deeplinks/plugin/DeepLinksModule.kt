package com.ahmedadeltito.catalog.deeplinks.plugin

import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkDispatcher
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkHandler
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkResult
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkUri
import dagger.MapKey
import dagger.Module
import dagger.Provides
import dagger.multibindings.Multibinds
import javax.inject.Singleton

/**
 * Dagger wiring for the deep-links plugin.
 *
 * ### The multibinding pattern
 *
 * Every feature that has a URL representation `@IntoMap`-binds a [DeepLinkHandler] keyed
 * by URL path. This module bootstraps the map (via `@Multibinds`, which lets Dagger create
 * an empty map when no one contributes) and wraps it in a [MapBackedDeepLinkDispatcher].
 *
 * ### Why keyed by path
 *
 * A URI like `catalog://product/abc123` has a well-defined "owner" — the first path
 * segment (`"product"`). Keyed multibindings let us route in O(1) instead of walking every
 * handler. If a handler needs more nuanced matching, it does that inside its `handle()`
 * method — the map is the fast pre-dispatch filter.
 *
 * ### Adding a new deep link
 *
 * 1. Feature plugin adds a `DeepLinkHandler` class.
 * 2. Feature plugin adds a `@Provides @IntoMap @DeepLinkPathKey("your-path") fun ...`
 *    method.
 * 3. Done. The dispatcher picks it up automatically.
 */
@Module
abstract class DeepLinksModule {

    /**
     * Declares the multibinding map without contributing to it. Ensures Dagger can build
     * an empty `Map<String, DeepLinkHandler>` when no feature has registered a handler,
     * instead of failing with "no binding for the map".
     */
    @Multibinds
    abstract fun handlers(): Map<String, DeepLinkHandler>

    companion object {

        @Provides
        @Singleton
        fun provideDispatcher(
            handlers: Map<String, @JvmSuppressWildcards DeepLinkHandler>
        ): DeepLinkDispatcher = MapBackedDeepLinkDispatcher(handlers = handlers)
    }
}

/**
 * The concrete dispatcher — looks up the handler by URI path and delegates. Returns
 * [DeepLinkResult.Unhandled] when no matching handler is registered.
 */
internal class MapBackedDeepLinkDispatcher(
    private val handlers: Map<String, DeepLinkHandler>
) : DeepLinkDispatcher {

    override fun dispatch(uri: DeepLinkUri): DeepLinkResult {
        val handler = handlers[uri.path] ?: return DeepLinkResult.Unhandled
        return handler.handle(uri) ?: DeepLinkResult.Unhandled
    }
}

/**
 * `@MapKey` for the deep-link multibinding. Feature plugins annotate their `@IntoMap`
 * bindings with `@DeepLinkPathKey("product")` etc.
 */
@MapKey
@Retention(AnnotationRetention.RUNTIME)
annotation class DeepLinkPathKey(val value: String)
