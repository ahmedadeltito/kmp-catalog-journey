package com.ahmedadeltito.catalog.network.api

/**
 * The single-method seam callers use to obtain a typed service (Retrofit interface, Ktor client,
 * whatever `:network-impl` decides). `:catalog-impl` calls `create<RestdbProductApiService>()`
 * and gets back a working instance — it never sees Retrofit itself.
 *
 * Erasing Retrofit here means:
 *   * Week 6 (KMP) can ship a Ktor-based ServiceFactory without touching :catalog-impl.
 *   * Tests can drop in a fake ServiceFactory that returns a hand-rolled service instance.
 */
interface ServiceFactory {
    fun <T : Any> create(serviceClass: Class<T>): T
}

/** Nicer call site — `factory.create<Foo>()` instead of `factory.create(Foo::class.java)`. */
inline fun <reified T : Any> ServiceFactory.create(): T = create(T::class.java)
