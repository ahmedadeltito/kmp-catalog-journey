package com.ahmedadeltito.catalog.ui.search

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.search.ByPriceAsc
import com.ahmedadeltito.catalog.domain.search.ByRatingDesc
import com.ahmedadeltito.catalog.domain.usecase.SearchProductsUseCase
import com.ahmedadeltito.catalog.testing.FakeProductRepository
import com.ahmedadeltito.catalog.testing.MainDispatcherRule
import com.ahmedadeltito.catalog.testing.SampleProducts
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModelWith(
        repo: FakeProductRepository = FakeProductRepository().withProducts(SampleProducts.All),
        debounceMillis: Long = 0L
    ): SearchViewModel = SearchViewModel(
        searchProducts = SearchProductsUseCase(repo),
        debounceMillis = debounceMillis
    )

    @Test
    fun `starts in Idle with the default sort strategy`() = runTest {
        val vm = viewModelWith()
        val state = vm.state.value
        assertThat(state).isInstanceOf(SearchUiState.Idle::class.java)
        assertThat(state.activeSort.id).isEqualTo("relevance")
    }

    @Test
    fun `blank input keeps us in Idle without touching the repo`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(repo)

        vm.onIntent(SearchUiIntent.QueryChanged("   "))
        advanceUntilIdle()

        assertThat(vm.state.value).isInstanceOf(SearchUiState.Idle::class.java)
        assertThat(repo.searchCallCount).isEqualTo(0)
    }

    @Test
    fun `free-text query with matches lands in Loaded`() = runTest {
        val vm = viewModelWith()
        vm.onIntent(SearchUiIntent.QueryChanged("keyboard"))
        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(SearchUiState.Loaded::class.java)
        assertThat((state as SearchUiState.Loaded).products).containsExactly(SampleProducts.Keyboard)
        assertThat(state.queryEcho).isEqualTo("keyboard")
    }

    @Test
    fun `query with zero matches lands in NoMatches with the echoed query`() = runTest {
        val vm = viewModelWith()
        vm.onIntent(SearchUiIntent.QueryChanged("does-not-exist"))
        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(SearchUiState.NoMatches::class.java)
        assertThat((state as SearchUiState.NoMatches).queryEcho).isEqualTo("does-not-exist")
    }

    @Test
    fun `category prefix filters by category`() = runTest {
        val vm = viewModelWith()
        vm.onIntent(SearchUiIntent.QueryChanged("category:kitchen"))
        advanceUntilIdle()

        val state = vm.state.value as SearchUiState.Loaded
        assertThat(state.products).containsExactly(SampleProducts.CoffeeMug)
    }

    @Test
    fun `network failure lands in Error and canRetry is true`() = runTest {
        val repo = FakeProductRepository()
            .withProducts(SampleProducts.All)
            .apply { failNextSearchWith = DomainError.Network }
        val vm = viewModelWith(repo)

        vm.onIntent(SearchUiIntent.QueryChanged("headphones"))
        advanceUntilIdle()

        val state = vm.state.value as SearchUiState.Error
        assertThat(state.canRetry).isTrue()
        assertThat(state.message).contains("connection")
    }

    @Test
    fun `Retry after Error re-runs the last query`() = runTest {
        val repo = FakeProductRepository()
            .withProducts(SampleProducts.All)
            .apply { failNextSearchWith = DomainError.Network }
        val vm = viewModelWith(repo)

        vm.onIntent(SearchUiIntent.QueryChanged("headphones"))
        advanceUntilIdle()
        assertThat(vm.state.value).isInstanceOf(SearchUiState.Error::class.java)

        vm.onIntent(SearchUiIntent.Retry)
        advanceUntilIdle()

        assertThat(vm.state.value).isInstanceOf(SearchUiState.Loaded::class.java)
        assertThat(repo.searchCallCount).isEqualTo(2)
    }

    @Test
    fun `SortSelected on Loaded resorts the current results without a new search`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(repo)
        vm.onIntent(SearchUiIntent.QueryChanged("e"))
        advanceUntilIdle()
        val callsBefore = repo.searchCallCount

        vm.onIntent(SearchUiIntent.SortSelected(ByPriceAsc))

        val state = vm.state.value as SearchUiState.Loaded
        assertThat(state.activeSort).isEqualTo(ByPriceAsc)
        val prices = state.products.map { it.priceCents }
        assertThat(prices).isInOrder()
        // Sorting is a local operation — no new server hit.
        assertThat(repo.searchCallCount).isEqualTo(callsBefore)
    }

    @Test
    fun `SortSelected before any results just updates the sort chip`() = runTest {
        val vm = viewModelWith()
        vm.onIntent(SearchUiIntent.SortSelected(ByRatingDesc))
        assertThat(vm.state.value.activeSort).isEqualTo(ByRatingDesc)
        assertThat(vm.state.value).isInstanceOf(SearchUiState.Idle::class.java)
    }

    @Test
    fun `OpenProduct emits a nav event without touching state`() = runTest {
        val vm = viewModelWith()
        vm.onIntent(SearchUiIntent.QueryChanged("keyboard"))
        advanceUntilIdle()
        val stateBefore = vm.state.value

        vm.navEvents.test {
            vm.onIntent(SearchUiIntent.OpenProduct(SampleProducts.Keyboard.id))
            assertThat(awaitItem())
                .isEqualTo(SearchNavEvent.NavigateToDetail(SampleProducts.Keyboard.id))
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(vm.state.value).isEqualTo(stateBefore)
    }
}
