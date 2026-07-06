package com.ahmedadeltito.catalog.plugin.api

/**
 * The universal plugin contract (Hexagonal & Plugin Architecture, §6.1).
 *
 * ### What a plugin is
 *
 * A plugin is a self-contained unit that packages one "capability" of the app — analytics,
 * navigation, catalog data, a feature screen — into three modules:
 *
 *   * `-api`   — the port (interfaces + types) plus a [Component] interface exposing what
 *                consumers can call
 *   * `-impl`  — the concrete adapter classes. Zero Dagger annotations. Pure Kotlin.
 *   * `-plugin` — the wiring layer: a Dagger `@Module` that constructs `-impl` classes, plus
 *                 a `object <X>Plugin : KernelPlugin<<X>Dependencies, <X>Component>` that
 *                 formalises what this plugin needs and what it exposes.
 *
 * ### Why the ceremony
 *
 * You could get away with just moving Dagger modules to a new folder. What you *couldn't*
 * do is state, in the type system, "here's what this plugin needs" and "here's what it
 * gives you back". [Dependency] and [Component] are those two contracts. In practice:
 *
 *   * The type parameter [Dependency] tells the kernel what it must inject in to build
 *     this plugin — an `HttpClientConfig` for the network plugin, a `Context` for the
 *     storage plugin, `Unit` for a self-contained one like `feature-search`.
 *   * The type parameter [Component] is a stable API surface for consumers — every
 *     downstream module asks for `catalogComponent.observeProductListUseCase`, not for
 *     individual `@Provides` methods. Changing the wiring inside a plugin doesn't ripple.
 *
 * ### Why not just use Dagger subcomponents?
 *
 * We could — the doc's §6.4 example does. Subcomponents are more idiomatic Dagger. But for
 * this codebase's size they add ceremony without meaningful payoff: we don't have per-plugin
 * scopes (yet), we don't have multi-graph lifecycle nuances, and every consumer already sees
 * one `@Singleton`-scoped `AppComponent`. Keeping the plugin as a plain interface + a Dagger
 * `@Module` on the side is the pragmatic middle ground:
 *
 *   * Type-level guarantees about what a plugin needs / provides (the two type parameters)
 *   * Standard Dagger for construction (no subcomponent boilerplate)
 *   * Zero runtime cost — [KernelPlugin] instances are `object` singletons
 *
 * A future course week may migrate to real subcomponents once we introduce feature-level
 * scoping (session scope, screen scope). Until then this contract carries the pattern.
 *
 * ### Reading `[Dependency, Component]`
 *
 *   * `KernelPlugin<Unit, TogglesComponent>` — plugin needs nothing external to boot; the
 *     component it exposes is `TogglesComponent`.
 *   * `KernelPlugin<NetworkDependencies, NetworkComponent>` — plugin needs an
 *     `HttpClientConfig` (bundled in `NetworkDependencies`); exposes a `ServiceFactory`
 *     via `NetworkComponent`.
 *
 * ### Why in its own module `:plugin-api`
 *
 * Split out of `:di-core` (which is an Android library — depends on `androidx.lifecycle`)
 * so that pure-Kotlin JVM plugin modules (`:network-plugin`, `:toggles-plugin`,
 * `:catalog-plugin`, `:analytics-plugin`, `:deep-links-plugin`) can depend on the contract
 * without inheriting the Android runtime. Adding an Android library dep to a Kotlin/JVM
 * module fails with "no matching variant" — the pure module keeps the graph unified.
 */
interface KernelPlugin<Dependency, Component> {

    /**
     * Build (or return the cached) [Component] for this plugin, given the [Dependency] it
     * needs from the host. Implementations typically hold a `@Volatile` cached component and
     * do double-checked locking — [Component] instances are `@Singleton`-shaped from the
     * kernel's perspective.
     */
    fun getComponent(dependency: Dependency): Component
}
