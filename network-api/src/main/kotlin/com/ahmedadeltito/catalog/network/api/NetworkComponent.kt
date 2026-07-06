package com.ahmedadeltito.catalog.network.api

/**
 * What the network plugin exposes to the rest of the app.
 *
 * ### Why a component interface at all
 *
 * Prior to Week 5, downstream code injected [ServiceFactory] directly via Dagger. That works
 * but leaks two facts: (a) that there's a class called `ServiceFactory`, and (b) that Dagger
 * knows how to construct one. The [NetworkComponent] interface hides both:
 *
 *   * Consumers grab `kernel.networkComponent.serviceFactory` — one API surface, stable across
 *     any implementation churn inside `:network-impl` or `:network-plugin`.
 *   * A future Ktor migration can rename or restructure things internally; as long as
 *     `NetworkComponent.serviceFactory` still exists, downstream doesn't care.
 *
 * ### Why the component is small
 *
 * The network plugin has one job: build typed services. If we later add DNS caching, HTTP-2
 * negotiation stats, or a custom `AuthSession` accessor, they'd surface as new properties on
 * this interface — one component per capability, additive changes.
 */
interface NetworkComponent {

    /** The [ServiceFactory] this plugin builds. Cached; safe to call from any thread. */
    val serviceFactory: ServiceFactory
}

/**
 * What the network plugin needs from the host to boot.
 *
 * `HttpClientConfig` isn't something the plugin can invent — it's the environment-specific
 * `baseUrl + apiKey + enableLogging` triple that `:app` builds from BuildConfig. Passing it
 * in via [NetworkDependencies] instead of a `@BindsInstance` on the AppComponent is what
 * turns the network plugin from an "implicit part of AppComponent" into a proper unit that
 * can be pulled out into its own graph later.
 */
interface NetworkDependencies {
    val httpClientConfig: HttpClientConfig
}
