package com.ahmedadeltito.catalog.ui.list

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.usecase.ListProductsUseCase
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
 * UDF flow under test:
 *
 *   [init]                       → Loading
 *   loadProducts() (happy path)  → Loaded(products)
 *   loadProducts() (empty)       → Empty
 *   loadProducts() (network)     → Error(Network, canRetry=true)
 *   loadProducts() (not found)   → Error(NotFound, canRetry=false)
 *   Refresh from Loaded          → Loaded(isRefreshing=true) → Loaded(isRefreshing=false)
 *   Retry from Error             → Loading → Loaded
 *   OpenProduct intent           → emits NavEvent, state unchanged
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ProductListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModelWith(repo: FakeProductRepository): ProductListViewModel =
        ProductListViewModel(ListProductsUseCase(repo))

    @Test
    fun `initial state is Loading`() = runTest {
        val vm = viewModelWith(FakeProductRepository().withProducts(SampleProducts.All))
        assertThat(vm.state.value).isEqualTo(ProductListUiState.Loading)
    }

    @Test
    fun `moves to Loaded on happy path`() = runTest {
        val vm = viewModelWith(FakeProductRepository().withProducts(SampleProducts.All))

        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(ProductListUiState.Loaded::class.java)
        assertThat((state as ProductListUiState.Loaded).products)
            .containsExactlyElementsIn(SampleProducts.All)
        assertThat(state.isRefreshing).isFalse()
    }

    @Test
    fun `moves to Empty when repository returns no products`() = runTest {
        val vm = viewModelWith(FakeProductRepository())

        advanceUntilIdle()

        assertThat(vm.state.value).isEqualTo(ProductListUiState.Empty)
    }

    @Test
    fun `moves to Error on network failure and canRetry is true`() = runTest {
        val repo = FakeProductRepository().apply { failNextListWith = DomainError.Network }
        val vm = viewModelWith(repo)

        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(ProductListUiState.Error::class.java)
        assertThat((state as ProductListUiState.Error).canRetry).isTrue()
    }

    @Test
    fun `NotFound error disables retry`() = runTest {
        val repo = FakeProductRepository().apply { failNextListWith = DomainError.NotFound }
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
        // We're now in Loaded(isRefreshing = false).

        vm.state.test {
            // Consume the current Loaded state.
            val loaded = awaitItem()
            assertThat(loaded).isInstanceOf(ProductListUiState.Loaded::class.java)

            vm.onIntent(ProductListUiIntent.Refresh)

            val refreshing = awaitItem() as ProductListUiState.Loaded
            assertThat(refreshing.isRefreshing).isTrue()
            assertThat(refreshing.products).isNotEmpty()

            advanceUntilIdle()

            val settled = awaitItem() as ProductListUiState.Loaded
            assertThat(settled.isRefreshing).isFalse()
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(repo.listCallCount).isEqualTo(2)
    }

    @Test
    fun `Retry from Error goes Loading then Loaded`() = runTest {
        val repo = FakeProductRepository().apply { failNextListWith = DomainError.Network }
        val vm = viewModelWith(repo)
        advanceUntilIdle()
        assertThat(vm.state.value).isInstanceOf(ProductListUiState.Error::class.java)

        // Second call succeeds — the fake already cleared the failure flag.
        repo.withProducts(SampleProducts.All)

        vm.state.test {
            assertThat(awaitItem()).isInstanceOf(ProductListUiState.Error::class.java)
            vm.onIntent(ProductListUiIntent.Retry)
            assertThat(awaitItem()).isEqualTo(ProductListUiState.Loading)
            advanceUntilIdle()
            assertThat(awaitItem()).isInstanceOf(ProductListUiState.Loaded::class.java)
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
}
