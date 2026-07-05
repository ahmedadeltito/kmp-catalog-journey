package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.search.ByPriceAsc
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.ahmedadeltito.catalog.domain.search.SortStrategy
import com.ahmedadeltito.catalog.testing.FakeProductRepository
import com.ahmedadeltito.catalog.testing.SampleProducts
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class SearchProductsUseCaseTest {

    @Test
    fun `empty query returns empty list without touching the repo`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val useCase = SearchProductsUseCase(repo)

        val result = useCase(SearchQuery.Empty, SortStrategy.Default)

        assertThat(result).isEmpty()
        assertThat(repo.searchCallCount).isEqualTo(0)
    }

    @Test
    fun `free-text query filters by name`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val useCase = SearchProductsUseCase(repo)

        val result = useCase(SearchQuery.FreeText("keyboard"), SortStrategy.Default)

        assertThat(result).containsExactly(SampleProducts.Keyboard)
    }

    @Test
    fun `category query filters by exact category`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val useCase = SearchProductsUseCase(repo)

        val result = useCase(SearchQuery.Category("kitchen"), SortStrategy.Default)

        assertThat(result).containsExactly(SampleProducts.CoffeeMug)
    }

    @Test
    fun `applies the sort strategy on top of the repository result`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val useCase = SearchProductsUseCase(repo)

        val result = useCase(SearchQuery.FreeText("e"), ByPriceAsc)

        // The 'e' free-text hits several products; whatever the set is, ByPriceAsc must sort it.
        val prices = result.map { it.priceCents }
        assertThat(prices).isInOrder()
    }

    @Test
    fun `propagates repository errors`() = runTest {
        val repo = FakeProductRepository()
            .withProducts(SampleProducts.All)
            .apply { failNextSearchWith = DomainError.Network }
        val useCase = SearchProductsUseCase(repo)

        val error = runCatching {
            useCase(SearchQuery.FreeText("headphones"), SortStrategy.Default)
        }.exceptionOrNull()

        assertThat(error).isInstanceOf(DomainError.Network::class.java)
    }
}
