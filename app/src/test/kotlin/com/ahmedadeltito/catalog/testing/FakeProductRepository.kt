package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery

/**
 * Hand-rolled fake for `ProductRepositoryPort`. Preferred over MockK for repository tests
 * because it's easier to read, keeps state, and can be reused across many tests.
 *
 *   val repo = FakeProductRepository().withProducts(SampleProducts.All)
 *   repo.failNextListWith = DomainError.Network
 *
 * MockK still shines for stub-heavy or one-off setups — see ViewModel tests for that side.
 */
class FakeProductRepository : ProductRepositoryPort {

    private val storage = mutableMapOf<ProductId, Product>()

    /** Set to non-null to make the next `listProducts()` call throw. Cleared automatically. */
    var failNextListWith: DomainError? = null

    /** Set to non-null to make the next `getProduct()` call throw. Cleared automatically. */
    var failNextGetWith: DomainError? = null

    /** Set to non-null to make the next `searchProducts()` call throw. Cleared automatically. */
    var failNextSearchWith: DomainError? = null

    var listCallCount: Int = 0
        private set

    var getCallCount: Int = 0
        private set

    var searchCallCount: Int = 0
        private set

    fun withProducts(products: List<Product>): FakeProductRepository = apply {
        storage.clear()
        products.forEach { storage[it.id] = it }
    }

    override suspend fun listProducts(): List<Product> {
        listCallCount++
        failNextListWith?.let { failNextListWith = null; throw it }
        return storage.values.toList()
    }

    override suspend fun getProduct(id: ProductId): Product {
        getCallCount++
        failNextGetWith?.let { failNextGetWith = null; throw it }
        return storage[id] ?: throw DomainError.NotFound
    }

    override suspend fun searchProducts(query: SearchQuery): List<Product> {
        searchCallCount++
        failNextSearchWith?.let { failNextSearchWith = null; throw it }
        val all = storage.values.toList()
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
}
