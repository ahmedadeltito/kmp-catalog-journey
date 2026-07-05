package com.ahmedadeltito.catalog.data.decorator

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Retry decorator specs. We use `runTest` + `currentTime` so `delay(...)` calls advance virtual
 * time — this whole file runs in milliseconds even though real backoffs would be seconds.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RetryingProductRepositoryTest {

    /** Delegate that fails N times with the given error, then succeeds with the given value. */
    private class ScriptedDelegate(
        private var failuresRemaining: Int,
        private val error: DomainError,
        private val successResult: List<Product> = emptyList()
    ) : ProductRepositoryPort {
        var callCount: Int = 0
            private set

        override suspend fun listProducts(): List<Product> {
            callCount++
            if (failuresRemaining > 0) {
                failuresRemaining--
                throw error
            }
            return successResult
        }

        override suspend fun getProduct(id: ProductId): Product = error("unused")
        override suspend fun searchProducts(query: SearchQuery): List<Product> = error("unused")
    }

    private val fastPolicy = RetryPolicy(
        maxAttempts = 3,
        baseDelayMillis = 100,
        maxDelayMillis = 500,
        backoffMultiplier = 2.0
    )

    @Test
    fun `succeeds on the first attempt without any delay`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 0, error = DomainError.Network)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        val result = repo.listProducts()

        assertThat(result).isEmpty()
        assertThat(delegate.callCount).isEqualTo(1)
        assertThat(currentTime).isEqualTo(0)
    }

    @Test
    fun `retries a transient failure and succeeds on the second attempt`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 1, error = DomainError.Network)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        repo.listProducts()

        assertThat(delegate.callCount).isEqualTo(2)
        // Attempt 1: t=0 (immediate). Attempt 2 waits baseDelay = 100 ms before firing.
        assertThat(currentTime).isEqualTo(100)
    }

    @Test
    fun `applies exponential backoff across multiple retries`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 2, error = DomainError.Network)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        repo.listProducts()

        assertThat(delegate.callCount).isEqualTo(3)
        // Attempt 1 at t=0. Attempt 2 waits 100 ms. Attempt 3 waits 200 ms more. Total 300.
        assertThat(currentTime).isEqualTo(300)
    }

    @Test
    fun `stops after maxAttempts and rethrows the last error`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 5, error = DomainError.Server)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        val error = runCatching { repo.listProducts() }.exceptionOrNull()

        assertThat(delegate.callCount).isEqualTo(fastPolicy.maxAttempts)
        assertThat(error).isInstanceOf(DomainError.Server::class.java)
    }

    @Test
    fun `does not retry NotFound — fails fast on the first attempt`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 5, error = DomainError.NotFound)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        val error = runCatching { repo.listProducts() }.exceptionOrNull()

        assertThat(delegate.callCount).isEqualTo(1)
        assertThat(error).isInstanceOf(DomainError.NotFound::class.java)
        assertThat(currentTime).isEqualTo(0)
    }

    @Test
    fun `does not retry Parsing errors`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 5, error = DomainError.Parsing)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        val error = runCatching { repo.listProducts() }.exceptionOrNull()

        assertThat(delegate.callCount).isEqualTo(1)
        assertThat(error).isInstanceOf(DomainError.Parsing::class.java)
    }

    @Test
    fun `does not retry Unknown errors`() = runTest {
        val delegate = ScriptedDelegate(
            failuresRemaining = 5,
            error = DomainError.Unknown(RuntimeException("boom"))
        )
        val repo = RetryingProductRepository(delegate, fastPolicy)

        val error = runCatching { repo.listProducts() }.exceptionOrNull()

        assertThat(delegate.callCount).isEqualTo(1)
        assertThat(error).isInstanceOf(DomainError.Unknown::class.java)
    }
}
