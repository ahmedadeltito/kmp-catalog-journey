package com.ahmedadeltito.catalog.ui.detail

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.usecase.ObserveProductDetailUseCase
import com.ahmedadeltito.catalog.domain.usecase.RefreshProductUseCase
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
class ProductDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModelWith(
        productId: ProductId,
        products: FakeProductRepository = FakeProductRepository(),
        favorites: FakeFavoriteRepository = FakeFavoriteRepository()
    ): ProductDetailViewModel =
        ProductDetailViewModel(
            rawProductId = productId.value,
            observeProductDetail = ObserveProductDetailUseCase(products, favorites),
            refreshProduct = RefreshProductUseCase(products),
            toggleFavorite = ToggleFavoriteUseCase(favorites)
        )

    @Test
    fun `moves to Loaded when product is in cache`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(SampleProducts.Headphones.id, products = repo)

        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(ProductDetailUiState.Loaded::class.java)
        assertThat((state as ProductDetailUiState.Loaded).item.product).isEqualTo(SampleProducts.Headphones)
    }

    @Test
    fun `NotFound refresh error against empty cache disables retry`() = runTest {
        // Product isn't in cache and the refresh reports NotFound.
        val repo = FakeProductRepository().apply { failNextRefreshProductWith = DomainError.NotFound }
        val vm = viewModelWith(ProductId("does-not-exist"), products = repo)

        advanceUntilIdle()

        val state = vm.state.value as ProductDetailUiState.Error
        assertThat(state.canRetry).isFalse()
    }

    @Test
    fun `Network refresh error against empty cache allows retry`() = runTest {
        val repo = FakeProductRepository().apply { failNextRefreshProductWith = DomainError.Network }
        val vm = viewModelWith(SampleProducts.Headphones.id, products = repo)

        advanceUntilIdle()

        val state = vm.state.value as ProductDetailUiState.Error
        assertThat(state.canRetry).isTrue()
    }

    @Test
    fun `Retry from Error transitions Loading then Loaded when cache is later populated`() = runTest {
        val repo = FakeProductRepository().apply { failNextRefreshProductWith = DomainError.Network }
        val vm = viewModelWith(SampleProducts.Keyboard.id, products = repo)
        advanceUntilIdle()
        assertThat(vm.state.value).isInstanceOf(ProductDetailUiState.Error::class.java)

        // Simulate the retry now succeeding — the cache gets the product from wherever it comes.
        repo.seed(SampleProducts.Keyboard)
        vm.onIntent(ProductDetailUiIntent.Retry)
        advanceUntilIdle()

        val settled = vm.state.value
        assertThat(settled).isInstanceOf(ProductDetailUiState.Loaded::class.java)
        assertThat((settled as ProductDetailUiState.Loaded).item.product).isEqualTo(SampleProducts.Keyboard)
    }

    @Test
    fun `Back emits PopBack nav event`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(SampleProducts.Headphones.id, products = repo)
        advanceUntilIdle()

        vm.navEvents.test {
            vm.onIntent(ProductDetailUiIntent.Back)
            assertThat(awaitItem()).isEqualTo(ProductDetailNavEvent.PopBack)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ToggleFavorite flips the heart`() = runTest {
        val products = FakeProductRepository().withProducts(SampleProducts.All)
        val favorites = FakeFavoriteRepository()
        val vm = viewModelWith(SampleProducts.Headphones.id, products = products, favorites = favorites)
        advanceUntilIdle()

        val before = vm.state.value as ProductDetailUiState.Loaded
        assertThat(before.item.isFavorite).isFalse()

        vm.onIntent(ProductDetailUiIntent.ToggleFavorite)
        advanceUntilIdle()

        val after = vm.state.value as ProductDetailUiState.Loaded
        assertThat(after.item.isFavorite).isTrue()
        assertThat(favorites.toggleCallCount).isEqualTo(1)
    }
}
