package com.ahmedadeltito.catalog.network.plugin

import com.ahmedadeltito.catalog.plugin.api.KernelPlugin
import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.network.api.NetworkComponent
import com.ahmedadeltito.catalog.network.api.NetworkDependencies
import com.ahmedadeltito.catalog.network.impl.RetrofitServiceFactory

/**
 * The [KernelPlugin] entry-point for the network capability.
 *
 * ### What this object is for
 *
 * `NetworkPlugin` is the **type-level declaration** that "the network plugin needs a
 * [NetworkDependencies] and gives back a [NetworkComponent]". [NetworkModule] does the
 * Dagger wiring; this object states the contract.
 *
 * For this codebase, [getComponent] is the "no Dagger available" path — a way to build the
 * network component from a plain factory call, useful for tests, previews, or a
 * hypothetical secondary process that doesn't have the app's `AppComponent`.
 *
 * The primary path (inside the app) is via Dagger: `AppComponent` includes [NetworkModule],
 * calls `networkComponent()`, and downstream reads from there. The plugin object is the
 * portable escape hatch.
 *
 * ### Why a double-checked-locked cached component
 *
 * Consumers may call [getComponent] more than once (a rare path — Dagger normally hands
 * out the cached `@Singleton`). Sharing one Retrofit / OkHttp client is desirable for
 * connection pooling, so we mirror the `@Singleton` guarantee here.
 */
object NetworkPlugin : KernelPlugin<NetworkDependencies, NetworkComponent> {

    @Volatile private var component: NetworkComponent? = null

    override fun getComponent(dependency: NetworkDependencies): NetworkComponent =
        component ?: synchronized(this) {
            component ?: createComponent(dependency.httpClientConfig).also { component = it }
        }

    private fun createComponent(config: HttpClientConfig): NetworkComponent {
        val factory = RetrofitServiceFactory(config)
        return object : NetworkComponent {
            override val serviceFactory = factory
        }
    }
}
