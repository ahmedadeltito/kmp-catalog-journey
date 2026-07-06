package com.ahmedadeltito.catalog.data.decorator

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.ProductRepositoryPort
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Retry decorator specs. We use `runTest` + `currentTime` so `delay(...)` calls advance
 * virtual time — this whole file runs in milliseconds even though real backoffs would be
 * seconds.
 *
 * ### Week 4 note
 *
 * The retry-worthy surface is `refreshProducts` / `refreshProduct` / `searchProducts`. Flow
 * observers pass through unchanged (Room doesn't fail transiently). Tests exercise the
 * side-effecty methods.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RetryingProductRepositoryTest {

    /** Delegate that fails N times with the given error, then succeeds. */
    private class ScriptedDelegate(
        private var failuresRemaining: Int,
        private val error: DomainError
    ) : ProductRepositoryPort {
        var callCount: Int = 0
            private set

        override fun observeProducts(): Flow<List<Product>> = emptyFlow()
        override fun observeProduct(id: ProductId): Flow<Product?> = flowOf(null)

        override suspend fun refreshProducts() {
            callCount++
            if (failuresRemaining > 0) {
                failuresRemaining--
                throw error
            }
        }

        override suspend fun refreshProduct(id: ProductId) = error("unused in this test")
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

        repo.refreshProducts()

        assertThat(delegate.callCount).isEqualTo(1)
        assertThat(currentTime).isEqualTo(0)
    }

    @Test
    fun `retries a transient failure and succeeds on the second attempt`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 1, error = DomainError.Network)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        repo.refreshProducts()

        assertThat(delegate.callCount).isEqualTo(2)
        assertThat(currentTime).isEqualTo(100)
    }

    @Test
    fun `applies exponential backoff across multiple retries`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 2, error = DomainError.Network)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        repo.refreshProducts()

        assertThat(delegate.callCount).isEqualTo(3)
        assertThat(currentTime).isEqualTo(300)
    }

    @Test
    fun `stops after maxAttempts and rethrows the last error`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 5, error = DomainError.Server)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        val error = runCatching { repo.refreshProducts() }.exceptionOrNull()

        assertThat(delegate.callCount).isEqualTo(fastPolicy.maxAttempts)
        assertThat(error).isInstanceOf(DomainError.Server::class.java)
    }

    @Test
    fun `does not retry NotFound, fails fast on the first attempt`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 5, error = DomainError.NotFound)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        val error = runCatching { repo.refreshProducts() }.exceptionOrNull()

        assertThat(delegate.callCount).isEqualTo(1)
        assertThat(error).isInstanceOf(DomainError.NotFound::class.java)
        assertThat(currentTime).isEqualTo(0)
    }

    @Test
    fun `does not retry Parsing errors`() = runTest {
        val delegate = ScriptedDelegate(failuresRemaining = 5, error = DomainError.Parsing)
        val repo = RetryingProductRepository(delegate, fastPolicy)

        val error = runCatching { repo.refreshProducts() }.exceptionOrNull()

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

        val error = runCatching { repo.refreshProducts() }.exceptionOrNull()

        assertThat(delegate.callCount).isEqualTo(1)
        assertThat(error).isInstanceOf(DomainError.Unknown::class.java)
    }
}
