package com.ahmedadeltito.catalog.data.decorator

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import kotlinx.coroutines.delay

/**
 * Decorator pattern — same interface as [ProductRepositoryPort], adds automatic retries with
 * exponential backoff for **transient** failures.
 *
 * Only [DomainError.Network] and [DomainError.Server] are retried. Everything else
 * ([DomainError.NotFound], [DomainError.Parsing], [DomainError.Unknown]) is rethrown immediately
 * — retrying a 404 or a JSON schema error is pure noise.
 *
 * Same shape as Week 4's WorkManager retry will use — we introduce the vocabulary here so it's
 * already familiar when we get there.
 */
class RetryingProductRepository(
    private val delegate: ProductRepositoryPort,
    private val policy: RetryPolicy = RetryPolicy()
) : ProductRepositoryPort {

    override suspend fun listProducts(): List<Product> =
        retrying { delegate.listProducts() }

    override suspend fun getProduct(id: ProductId): Product =
        retrying { delegate.getProduct(id) }

    override suspend fun searchProducts(query: SearchQuery): List<Product> =
        retrying { delegate.searchProducts(query) }

    private suspend inline fun <T> retrying(block: () -> T): T {
        var lastError: Throwable? = null
        for (attempt in 0 until policy.maxAttempts) {
            val wait = policy.delayForAttempt(attempt)
            if (wait > 0) delay(wait)
            try {
                return block()
            } catch (e: DomainError) {
                if (!e.isTransient()) throw e   // fail fast — retrying won't help.
                lastError = e
                // fall through to the next attempt
            }
        }
        throw lastError ?: DomainError.Unknown(null)
    }

    private fun DomainError.isTransient(): Boolean = when (this) {
        DomainError.Network, DomainError.Server -> true
        DomainError.NotFound, DomainError.Parsing, is DomainError.Unknown -> false
    }
}
