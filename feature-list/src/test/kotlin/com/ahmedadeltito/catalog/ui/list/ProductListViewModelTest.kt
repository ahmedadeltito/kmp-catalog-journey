package com.ahmedadeltito.catalog.ui.list

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.usecase.ObserveProductListUseCase
import com.ahmedadeltito.catalog.domain.usecase.RefreshProductsUseCase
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

/**
 * Week 4 offline-first UDF flow:
 *
 *   [init]                             → Loading
 *   cache emits + refresh succeeds     → Loaded(items, isRefreshing=false)
 *   cache emits empty + refresh succeeds → Empty
 *   cache empty + refresh fails         → Error(canRetry=true|false)
 *   Refresh from Loaded                 → Loaded(isRefreshing=true) → (isRefreshing=false)
 *   Retry from Error                    → Loading → Loaded
 *   OpenProduct intent                  → nav event, state unchanged
 *   ToggleFavorite                      → cache re-emits with heart flipped
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProductListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModelWith(
        products: FakeProductRepository = FakeProductRepository(),
        favorites: FakeFavoriteRepository = FakeFavoriteRepository()
    ): ProductListViewModel =
        ProductListViewModel(
            observeProductList = ObserveProductListUseCase(products, favorites),
            refreshProducts = RefreshProductsUseCase(products),
            toggleFavorite = ToggleFavoriteUseCase(favorites)
        )

    @Test
    fun `initial state is Loading before observers emit`() = runTest {
        val vm = viewModelWith(FakeProductRepository().withProducts(SampleProducts.All))
        assertThat(vm.state.value).isEqualTo(ProductListUiState.Loading)
    }

    @Test
    fun `moves to Loaded when cache has products`() = runTest {
        val vm = viewModelWith(FakeProductRepository().withProducts(SampleProducts.All))

        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(ProductListUiState.Loaded::class.java)
        val loaded = state as ProductListUiState.Loaded
        assertThat(loaded.items.map { it.product }).containsExactlyElementsIn(SampleProducts.All)
        assertThat(loaded.isRefreshing).isFalse()
    }

    @Test
    fun `moves to Empty when refresh succeeds against empty cache`() = runTest {
        val vm = viewModelWith(FakeProductRepository())

        advanceUntilIdle()

        assertThat(vm.state.value).isEqualTo(ProductListUiState.Empty)
    }

    @Test
    fun `moves to Error on network failure and canRetry is true`() = runTest {
        val repo = FakeProductRepository().apply { failNextRefreshWith = DomainError.Network }
        val vm = viewModelWith(repo)

        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(ProductListUiState.Error::class.java)
        assertThat((state as ProductListUiState.Error).canRetry).isTrue()
    }

    @Test
    fun `NotFound error disables retry`() = runTest {
        val repo = FakeProductRepository().apply { failNextRefreshWith = DomainError.NotFound }
        val vm = viewModelWith(repo)

        advanceUntilIdle()

        val state = vm.state.value as ProductListUiState.Error
        assertThat(state.canRetry).isFalse()
    }

    @Test
    fun `Refresh keeps items visible and toggles isRefreshing`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(repo)
        advanceUntilIdle()

        vm.state.test {
            val loaded = awaitItem()
            assertThat(loaded).isInstanceOf(ProductListUiState.Loaded::class.java)

            vm.onIntent(ProductListUiIntent.Refresh)

            val refreshing = awaitItem() as ProductListUiState.Loaded
            assertThat(refreshing.isRefreshing).isTrue()
            assertThat(refreshing.items).isNotEmpty()

            advanceUntilIdle()

            val settled = awaitItem() as ProductListUiState.Loaded
            assertThat(settled.isRefreshing).isFalse()
            cancelAndIgnoreRemainingEvents()
        }

        // Initial refresh on init + user-triggered refresh = 2 calls.
        assertThat(repo.refreshProductsCallCount).isEqualTo(2)
    }

    @Test
    fun `Retry from Error goes Loading then Loaded`() = runTest {
        val repo = FakeProductRepository().apply { failNextRefreshWith = DomainError.Network }
        val vm = viewModelWith(repo)
        advanceUntilIdle()
        assertThat(vm.state.value).isInstanceOf(ProductListUiState.Error::class.java)

        // Second call succeeds — the fake already cleared the failure flag, seed products now.
        repo.withProducts(SampleProducts.All)

        vm.state.test {
            assertThat(awaitItem()).isInstanceOf(ProductListUiState.Error::class.java)
            vm.onIntent(ProductListUiIntent.Retry)
            assertThat(awaitItem()).isEqualTo(ProductListUiState.Loading)
            advanceUntilIdle()
            // Cache emission arrives before the refresh-completion state update.
            skipItems(0)
            val final = expectMostRecentItem()
            assertThat(final).isInstanceOf(ProductListUiState.Loaded::class.java)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `OpenProduct emits a nav event without touching state`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(repo)
        advanceUntilIdle()
        val beforeState = vm.state.value

        vm.navEvents.test {
            vm.onIntent(ProductListUiIntent.OpenProduct(SampleProducts.Keyboard.id))
            val event = awaitItem()
            assertThat(event).isEqualTo(
                ProductListNavEvent.NavigateToDetail(SampleProducts.Keyboard.id)
            )
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(vm.state.value).isEqualTo(beforeState)
    }

    @Test
    fun `ToggleFavorite flips the heart on the corresponding item`() = runTest {
        val products = FakeProductRepository().withProducts(SampleProducts.All)
        val favorites = FakeFavoriteRepository()
        val vm = viewModelWith(products, favorites)
        advanceUntilIdle()

        val before = vm.state.value as ProductListUiState.Loaded
        val keyboardItemBefore = before.items.first { it.product.id == SampleProducts.Keyboard.id }
        assertThat(keyboardItemBefore.isFavorite).isFalse()

        vm.onIntent(ProductListUiIntent.ToggleFavorite(SampleProducts.Keyboard.id))
        advanceUntilIdle()

        val after = vm.state.value as ProductListUiState.Loaded
        val keyboardItemAfter = after.items.first { it.product.id == SampleProducts.Keyboard.id }
        assertThat(keyboardItemAfter.isFavorite).isTrue()
        assertThat(favorites.toggleCallCount).isEqualTo(1)
    }
}
