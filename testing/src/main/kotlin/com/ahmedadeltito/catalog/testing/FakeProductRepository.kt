package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Hand-rolled fake for `ProductRepositoryPort`. Preferred over MockK for repository tests
 * because it's easier to read, keeps state, and can be reused across many tests.
 *
 * ### Week 4 reshape
 *
 * The port now exposes reactive reads (`observeProducts`, `observeProduct`) plus explicit
 * `refresh*` triggers. This fake backs everything with a `MutableStateFlow` — cheap, thread-safe,
 * and re-emits automatically when tests seed data mid-flow.
 *
 *   val repo = FakeProductRepository().withProducts(SampleProducts.All)
 *   repo.failNextRefreshWith = DomainError.Network
 *
 * By default `refreshProducts()` is a no-op that succeeds — the fake already has whatever
 * data tests seeded via `withProducts`. Tests that want to model network behavior can set
 * `failNextRefreshWith` or hook `onRefreshProducts`.
 */
class FakeProductRepository : ProductRepositoryPort {

    private val storage = MutableStateFlow<Map<ProductId, Product>>(emptyMap())

    /** Set to non-null to make the next `refreshProducts()` call throw. Cleared automatically. */
    var failNextRefreshWith: DomainError? = null

    /** Set to non-null to make the next `refreshProduct()` call throw. Cleared automatically. */
    var failNextRefreshProductWith: DomainError? = null

    /** Set to non-null to make the next `searchProducts()` call throw. Cleared automatically. */
    var failNextSearchWith: DomainError? = null

    /**
     * Optional hook: if non-null, replaces the default `refreshProducts()` behavior. Useful
     * for tests that want to model a network round-trip that appends new data to the cache.
     */
    var onRefreshProducts: (suspend () -> List<Product>)? = null

    var refreshProductsCallCount: Int = 0
        private set

    var refreshProductCallCount: Int = 0
        private set

    var searchCallCount: Int = 0
        private set

    fun withProducts(products: List<Product>): FakeProductRepository = apply {
        storage.value = products.associateBy { it.id }
    }

    override fun observeProducts(): Flow<List<Product>> =
        storage.map { it.values.toList() }

    override fun observeProduct(id: ProductId): Flow<Product?> =
        storage.map { it[id] }

    override suspend fun refreshProducts() {
        refreshProductsCallCount++
        failNextRefreshWith?.let { failNextRefreshWith = null; throw it }
        val fresh = onRefreshProducts?.invoke()
        if (fresh != null) storage.value = fresh.associateBy { it.id }
    }

    override suspend fun refreshProduct(id: ProductId) {
        refreshProductCallCount++
        failNextRefreshProductWith?.let { failNextRefreshProductWith = null; throw it }
        // Default: no-op. Tests that need to model a single-product refresh can call
        // withProducts(...) with the updated product before invoking.
    }

    override suspend fun searchProducts(query: SearchQuery): List<Product> {
        searchCallCount++
        failNextSearchWith?.let { failNextSearchWith = null; throw it }
        val all = storage.value.values.toList()
        return when (query) {
            SearchQuery.Empty -> emptyList()
            is SearchQuery.FreeText -> {
                val needle = query.text.lowercase()
                all.filter {
                    it.name.lowercase().contains(needle) ||
                        it.description.lowercase().contains(needle)
                }
            }
            is SearchQuery.Category -> all.filter { it.category == query.category }
        }
    }

    /**
     * Seed a new product into the fake without triggering a refresh — useful for tests that
     * simulate "cache is populated ahead of time" scenarios.
     */
    fun seed(product: Product) {
        storage.update { it + (product.id to product) }
    }
}
