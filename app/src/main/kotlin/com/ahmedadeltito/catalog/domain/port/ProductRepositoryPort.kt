package com.ahmedadeltito.catalog.domain.port

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.search.SearchQuery

/**
 * The domain's contract for reading products. This is a **port** in the hexagonal sense: it names
 * what the business needs without saying who fulfills it.
 *
 * In Week 1 there is exactly one adapter behind it (`ProductRepository` → restdb via Retrofit).
 * In later weeks the same port will get a cache adapter (Room), an offline-first decorator, a
 * KMP-shared implementation, etc. — none of which the use cases will notice, because they only
 * see this interface.
 *
 * Rules for ports:
 *  - Return domain types, never DTOs.
 *  - Throw `DomainError` (via mapping in the adapter), never framework exceptions.
 *  - Suspend functions here — coroutines are a Kotlin concern, not a framework one.
 */
interface ProductRepositoryPort {

    /** Fetch all products. Returns an empty list if the collection is empty. */
    suspend fun listProducts(): List<Product>

    /** Fetch one product by id. Throws `DomainError.NotFound` when it does not exist. */
    suspend fun getProduct(id: ProductId): Product

    /**
     * Search products by a strong-typed [SearchQuery].
     *
     * Week 2 implementation fetches everything and filters client-side — restdb supports
     * server-side filtering, but pushing that concern in comes in Week 4 where we introduce the
     * offline cache and want the query to hit the cache first anyway. The port stays the same
     * either way; only the adapter changes.
     *
     * Returns an empty list for [SearchQuery.Empty] — the ViewModel is expected to short-circuit
     * this case, but the port stays honest if it does get called.
     */
    suspend fun searchProducts(query: SearchQuery): List<Product>
}
