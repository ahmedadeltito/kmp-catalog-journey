package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.testing.FakeProductRepository
import com.ahmedadeltito.catalog.testing.SampleProducts
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Week 1 use cases are thin, so their tests are thin too. The value here is proving that the
 * *contract* is honoured: what the port returns is what the use case returns, and errors flow
 * through untouched. When Weeks 4/5 add filtering / merging logic, these tests are the anchor
 * to keep the behaviour honest.
 */
class ListProductsUseCaseTest {

    @Test
    fun `returns products from the repository`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val useCase = ListProductsUseCase(repo)

        val result = useCase()

        assertThat(result).containsExactlyElementsIn(SampleProducts.All).inOrder()
        assertThat(repo.listCallCount).isEqualTo(1)
    }

    @Test
    fun `returns empty list when repository is empty`() = runTest {
        val repo = FakeProductRepository()
        val useCase = ListProductsUseCase(repo)

        val result = useCase()

        assertThat(result).isEmpty()
    }

    @Test
    fun `propagates repository errors`() = runTest {
        val repo = FakeProductRepository().apply { failNextListWith = DomainError.Network }
        val useCase = ListProductsUseCase(repo)

        val error = runCatching { useCase() }.exceptionOrNull()

        assertThat(error).isInstanceOf(DomainError.Network::class.java)
    }
}
