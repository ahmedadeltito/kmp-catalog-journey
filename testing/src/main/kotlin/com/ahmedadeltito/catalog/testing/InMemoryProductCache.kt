package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.ProductCache
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Pure-Kotlin [ProductCache] backed by an in-memory map. Semantically equivalent to
 * [com.ahmedadeltito.catalog.storage.impl.RoomProductCache] — the whole point of the
 * `ProductCacheContract` tests is to prove that the two behave identically.
 *
 * ### Why we ship this alongside the Room impl
 *
 * Three real-world use cases:
 *   1. **Unit tests** — a fast in-memory cache without Robolectric.
 *   2. **A worked example of the plugin swap** — proves that :catalog-impl really does depend
 *      on the port and only the port. Swap the cache at DI wiring time; nothing else changes.
 *   3. **Preview / demo builds** — the sample app could use this to run without a DB.
 *
 * Not intended for production — no persistence across process death.
 */
class InMemoryProductCache : ProductCache {

    private val products = MutableStateFlow<Map<ProductId, Product>>(emptyMap())
    private val writeLock = Mutex()

    override fun observeProducts(): Flow<List<Product>> =
        products.map { it.values.toList() }.distinctUntilChanged()

    override fun observeProduct(id: ProductId): Flow<Product?> =
        products.map { it[id] }.distinctUntilChanged()

    override suspend fun snapshot(): List<Product> = products.value.values.toList()

    override suspend fun replaceAll(products: List<Product>) {
        writeLock.withLock {
            this.products.value = products.associateBy { it.id }
        }
    }

    override suspend fun upsert(product: Product) {
        writeLock.withLock {
            products.value = products.value + (product.id to product)
        }
    }

    override suspend fun clear() {
        writeLock.withLock {
            products.value = emptyMap()
        }
    }
}
