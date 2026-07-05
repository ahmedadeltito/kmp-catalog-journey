package com.ahmedadeltito.catalog.domain.port

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId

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
}
