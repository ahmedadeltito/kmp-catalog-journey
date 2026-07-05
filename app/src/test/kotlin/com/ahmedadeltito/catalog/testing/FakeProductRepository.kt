package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort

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

    var listCallCount: Int = 0
        private set

    var getCallCount: Int = 0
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
}
