package com.ahmedadeltito.catalog.ui.detail

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.usecase.GetProductUseCase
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
        repo: FakeProductRepository,
        productId: ProductId
    ): ProductDetailViewModel =
        // VM's assisted-inject constructor takes a raw String — see the class comment for why.
        ProductDetailViewModel(productId.value, GetProductUseCase(repo))

    @Test
    fun `moves to Loaded on happy path`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(repo, SampleProducts.Headphones.id)

        advanceUntilIdle()

        val state = vm.state.value
        assertThat(state).isInstanceOf(ProductDetailUiState.Loaded::class.java)
        assertThat((state as ProductDetailUiState.Loaded).product).isEqualTo(SampleProducts.Headphones)
    }

    @Test
    fun `NotFound disables retry`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(repo, ProductId("does-not-exist"))

        advanceUntilIdle()

        val state = vm.state.value as ProductDetailUiState.Error
        assertThat(state.canRetry).isFalse()
    }

    @Test
    fun `Network error allows retry`() = runTest {
        val repo = FakeProductRepository()
            .withProducts(SampleProducts.All)
            .apply { failNextGetWith = DomainError.Network }
        val vm = viewModelWith(repo, SampleProducts.Headphones.id)

        advanceUntilIdle()

        val state = vm.state.value as ProductDetailUiState.Error
        assertThat(state.canRetry).isTrue()
    }

    @Test
    fun `Retry from Error transitions Loading then Loaded`() = runTest {
        val repo = FakeProductRepository()
            .withProducts(SampleProducts.All)
            .apply { failNextGetWith = DomainError.Network }
        val vm = viewModelWith(repo, SampleProducts.Keyboard.id)
        advanceUntilIdle()

        vm.state.test {
            assertThat(awaitItem()).isInstanceOf(ProductDetailUiState.Error::class.java)
            vm.onIntent(ProductDetailUiIntent.Retry)
            assertThat(awaitItem()).isEqualTo(ProductDetailUiState.Loading)
            advanceUntilIdle()
            val loaded = awaitItem()
            assertThat(loaded).isInstanceOf(ProductDetailUiState.Loaded::class.java)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `Back emits PopBack nav event`() = runTest {
        val repo = FakeProductRepository().withProducts(SampleProducts.All)
        val vm = viewModelWith(repo, SampleProducts.Headphones.id)
        advanceUntilIdle()

        vm.navEvents.test {
            vm.onIntent(ProductDetailUiIntent.Back)
            assertThat(awaitItem()).isEqualTo(ProductDetailNavEvent.PopBack)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
