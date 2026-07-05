package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.testing.FakeProductRepository
import com.ahmedadeltito.catalog.testing.SampleProducts
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetProductUseCaseTest {

    @Test
    fun `returns the product for a known id`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val useCase = GetProductUseCase(repo)

        val result = useCase(SampleProducts.Keyboard.id)

        assertThat(result).isEqualTo(SampleProducts.Keyboard)
        assertThat(repo.getCallCount).isEqualTo(1)
    }

    @Test
    fun `throws NotFound for a missing id`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val useCase = GetProductUseCase(repo)

        val error = runCatching { useCase(ProductId("does-not-exist")) }.exceptionOrNull()

        assertThat(error).isEqualTo(DomainError.NotFound)
    }

    @Test
    fun `propagates repository errors`() = runTest {
        val repo = FakeProductRepository()
            .withProducts(SampleProducts.All)
            .apply { failNextGetWith = DomainError.Server }
        val useCase = GetProductUseCase(repo)

        val error = runCatching { useCase(SampleProducts.Headphones.id) }.exceptionOrNull()

        assertThat(error).isInstanceOf(DomainError.Server::class.java)
    }
}
