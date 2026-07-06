package com.ahmedadeltito.catalog.data

import com.ahmedadeltito.catalog.data.remote.RestdbProductApiService
import com.ahmedadeltito.catalog.data.remote.mapper.ProductMapper.toDomain
import com.ahmedadeltito.catalog.data.remote.mapper.ProductMapper.toDomainOrNull
import com.ahmedadeltito.catalog.data.remote.toDomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.ahmedadeltito.catalog.network.api.ServiceFactory
import com.ahmedadeltito.catalog.network.api.create
import javax.inject.Inject

/**
 * Week 1 adapter: talks straight to restdb. Later weeks will swap this out (or wrap it in a
 * decorator) without changing the port or anything above it.
 *
 * Week 3A change: the constructor takes a [ServiceFactory] rather than a Retrofit service
 * directly. That keeps :catalog-impl free of any Retrofit setup — it just says "give me an
 * instance of this interface". Which HTTP client actually lives underneath is :network-impl's
 * problem, and Week 6 (KMP) can substitute Ktor without touching anything here.
 *
 * Responsibilities kept **inside** the repository:
 *  - Calling the remote API.
 *  - Mapping DTOs to domain models (via `ProductMapper`).
 *  - Mapping framework exceptions to `DomainError` (via `toDomainError`).
 *
 * Responsibilities kept **outside** the repository:
 *  - Business rules (belong in use cases).
 *  - UI concerns like formatting money (belong in ViewModels).
 */
class ProductRepository @Inject constructor(
    serviceFactory: ServiceFactory
) : ProductRepositoryPort {

    private val api: RestdbProductApiService = serviceFactory.create()

    override suspend fun listProducts(): List<Product> = try {
        api.listProducts().mapNotNull { it.toDomainOrNull() }
    } catch (t: Throwable) {
        throw t.toDomainError()
    }

    override suspend fun getProduct(id: ProductId): Product = try {
        api.getProduct(id.value).toDomain()
    } catch (t: Throwable) {
        // Restdb answers a missing id with 404 → mapper turns it into DomainError.NotFound.
        // If the row exists but is malformed, ProductMapper.toDomain throws DomainError.Parsing.
        throw t.toDomainError()
    }

    override suspend fun searchProducts(query: SearchQuery): List<Product> {
        if (query is SearchQuery.Empty) return emptyList()

        val all = listProducts()   // Week 4 will swap this for a cache-first read.
        return when (query) {
            SearchQuery.Empty -> emptyList()
            is SearchQuery.FreeText -> all.filter { it.matchesFreeText(query.text) }
            is SearchQuery.Category -> all.filter { it.category == query.category }
        }
    }

    private fun Product.matchesFreeText(text: String): Boolean {
        val needle = text.lowercase()
        return name.lowercase().contains(needle) || description.lowercase().contains(needle)
    }
}
