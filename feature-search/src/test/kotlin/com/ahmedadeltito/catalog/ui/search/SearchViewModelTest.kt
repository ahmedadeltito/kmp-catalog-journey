package com.ahmedadeltito.catalog.ui.search

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.search.ByPriceAsc
import com.ahmedadeltito.catalog.domain.search.ByRatingDesc
import com.ahmedadeltito.catalog.domain.usecase.SearchProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.ToggleFavoriteUseCase
import com.ahmedadeltito.catalog.testing.FakeFavoriteRepository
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
        products: FakeProductRepository = FakeProductRepository().withProducts(SampleProducts.All),
        favorites: FakeFavoriteRepository = FakeFavoriteRepository(),
        debounceMillis: Long = 0L
    ): SearchViewModel = SearchViewModel(
        searchProducts = SearchProductsUseCase(products, favorites),
        toggleFavorite = ToggleFavoriteUseCase(favorites),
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
        val vm = viewModelWith(products = repo)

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
        val loaded = state as SearchUiState.Loaded
        assertThat(loaded.items.map { it.product }).containsExactly(SampleProducts.Keyboard)
        assertThat(loaded.queryEcho).isEqualTo("keyboard")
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
        assertThat(state.items.map { it.product }).containsExactly(SampleProducts.CoffeeMug)
    }

    @Test
    fun `network failure lands in Error and canRetry is true`() = runTest {
        val repo = FakeProductRepository()
            .withProducts(SampleProducts.All)
            .apply { failNextSearchWith = DomainError.Network }
        val vm = viewModelWith(products = repo)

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
        val vm = viewModelWith(products = repo)

        vm.onIntent(SearchUiIntent.QueryChanged("headphones"))
        advanceUntilIdle()
        assertThat(vm.state.value).isInstanceOf(SearchUiState.Error::class.java)

        vm.onIntent(SearchUiIntent.Retry)
        advanceUntilIdle()

        assertThat(vm.state.value).isInstanceOf(SearchUiState.Loaded::class.java)
        assertThat(repo.searchCallCount).isEqualTo(2)
    }

    @Test
    fun `SortSelected on Loaded re-runs the search with the new sort`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(products = repo)
        vm.onIntent(SearchUiIntent.QueryChanged("e"))
        advanceUntilIdle()
        val callsBefore = repo.searchCallCount

        vm.onIntent(SearchUiIntent.SortSelected(ByPriceAsc))
        advanceUntilIdle()

        val state = vm.state.value as SearchUiState.Loaded
        assertThat(state.activeSort).isEqualTo(ByPriceAsc)
        val prices = state.items.map { it.product.priceCents }
        assertThat(prices).isInOrder()
        // Sort re-runs the search once more so favorite state stays fresh (Week 4 change).
        assertThat(repo.searchCallCount).isEqualTo(callsBefore + 1)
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

    @Test
    fun `ToggleFavorite flips the heart in the current results`() = runTest {
        val products = FakeProductRepository().withProducts(SampleProducts.All)
        val favorites = FakeFavoriteRepository()
        val vm = viewModelWith(products = products, favorites = favorites)
        vm.onIntent(SearchUiIntent.QueryChanged("keyboard"))
        advanceUntilIdle()

        val before = vm.state.value as SearchUiState.Loaded
        assertThat(before.items.single().isFavorite).isFalse()

        vm.onIntent(SearchUiIntent.ToggleFavorite(SampleProducts.Keyboard.id))
        advanceUntilIdle()

        val after = vm.state.value as SearchUiState.Loaded
        assertThat(after.items.single().isFavorite).isTrue()
    }
}
