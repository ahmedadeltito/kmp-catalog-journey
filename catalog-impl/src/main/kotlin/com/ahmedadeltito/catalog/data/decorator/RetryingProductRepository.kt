package com.ahmedadeltito.catalog.data.decorator

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

/**
 * Decorator pattern — same interface as [ProductRepositoryPort], adds automatic retries with
 * exponential backoff for **transient** failures.
 *
 * ### Week 4 note on Flow-typed methods
 *
 * `observeProducts()` and `observeProduct(id)` are pass-through — Room-backed flows don't
 * fail with transient errors that retrying could fix. The interesting retry surface is the
 * side-effecty methods (refresh + search), same as logging.
 *
 * Only [DomainError.Network] and [DomainError.Server] are retried. Everything else
 * ([DomainError.NotFound], [DomainError.Parsing], [DomainError.Unknown]) is rethrown
 * immediately — retrying a 404 or a JSON schema error is pure noise.
 *
 * Same vocabulary WorkManager uses under the hood — introducing it in-process now makes the
 * background-worker retry policy feel obvious rather than novel.
 */
class RetryingProductRepository(
    private val delegate: ProductRepositoryPort,
    private val policy: RetryPolicy = RetryPolicy()
) : ProductRepositoryPort {

    override fun observeProducts(): Flow<List<Product>> = delegate.observeProducts()

    override fun observeProduct(id: ProductId): Flow<Product?> = delegate.observeProduct(id)

    override suspend fun refreshProducts(): Unit =
        retrying { delegate.refreshProducts() }

    override suspend fun refreshProduct(id: ProductId): Unit =
        retrying { delegate.refreshProduct(id) }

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
                if (!e.isTransient()) throw e
                lastError = e
            }
        }
        throw lastError ?: DomainError.Unknown(null)
    }

    private fun DomainError.isTransient(): Boolean = when (this) {
        DomainError.Network, DomainError.Server -> true
        DomainError.NotFound, DomainError.Parsing, is DomainError.Unknown -> false
    }
}
