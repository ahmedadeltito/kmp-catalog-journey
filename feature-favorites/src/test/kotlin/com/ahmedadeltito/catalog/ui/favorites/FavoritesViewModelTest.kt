package com.ahmedadeltito.catalog.ui.favorites

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.usecase.ObserveFavoriteProductsUseCase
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
 * The Favorites VM has less state than List/Detail because the "product cache" and "favorite
 * set" are already assembled by [ObserveFavoriteProductsUseCase]. All the VM does is map
 * that stream to the sealed UI state — but the interesting behaviour is that the stream
 * *only* runs while the state is being collected (WhileSubscribed).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun viewModelWith(
        products: FakeProductRepository = FakeProductRepository().withProducts(SampleProducts.All),
        favorites: FakeFavoriteRepository = FakeFavoriteRepository()
    ): FavoritesViewModel =
        FavoritesViewModel(
            observeFavoriteProducts = ObserveFavoriteProductsUseCase(products, favorites),
            toggleFavorite = ToggleFavoriteUseCase(favorites)
        )

    @Test
    fun `starts as Loading until first collector attaches`() = runTest {
        // Without any active collector the state is the initial value.
        val vm = viewModelWith()
        assertThat(vm.state.value).isEqualTo(FavoritesUiState.Loading)
    }

    @Test
    fun `emits Empty when no favorites exist`() = runTest {
        val vm = viewModelWith()

        vm.state.test {
            assertThat(awaitItem()).isEqualTo(FavoritesUiState.Loading)
            assertThat(awaitItem()).isEqualTo(FavoritesUiState.Empty)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits Loaded with only favorited products`() = runTest {
        val favorites = FakeFavoriteRepository().withFavorites(setOf(SampleProducts.Keyboard.id))
        val vm = viewModelWith(favorites = favorites)

        vm.state.test {
            assertThat(awaitItem()).isEqualTo(FavoritesUiState.Loading)
            val loaded = awaitItem() as FavoritesUiState.Loaded
            assertThat(loaded.items).hasSize(1)
            assertThat(loaded.items.single().product).isEqualTo(SampleProducts.Keyboard)
            assertThat(loaded.items.single().isFavorite).isTrue()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ToggleFavorite removes an item from the list optimistically`() = runTest {
        val favorites = FakeFavoriteRepository().withFavorites(setOf(SampleProducts.Keyboard.id))
        val vm = viewModelWith(favorites = favorites)

        vm.state.test {
            assertThat(awaitItem()).isEqualTo(FavoritesUiState.Loading)
            assertThat(awaitItem()).isInstanceOf(FavoritesUiState.Loaded::class.java)

            vm.onIntent(FavoritesUiIntent.ToggleFavorite(SampleProducts.Keyboard.id))
            advanceUntilIdle()

            assertThat(awaitItem()).isEqualTo(FavoritesUiState.Empty)
            cancelAndIgnoreRemainingEvents()
        }
        assertThat(favorites.toggleCallCount).isEqualTo(1)
    }

    @Test
    fun `OpenProduct emits a nav event without touching state`() = runTest {
        val favorites = FakeFavoriteRepository().withFavorites(setOf(SampleProducts.Headphones.id))
        val vm = viewModelWith(favorites = favorites)

        vm.state.test { // Keep collection alive so the underlying flow runs.
            awaitItem() // Loading
            awaitItem() // Loaded

            vm.navEvents.test {
                vm.onIntent(FavoritesUiIntent.OpenProduct(SampleProducts.Headphones.id))
                assertThat(awaitItem())
                    .isEqualTo(FavoritesNavEvent.NavigateToDetail(SampleProducts.Headphones.id))
                cancelAndIgnoreRemainingEvents()
            }

            cancelAndIgnoreRemainingEvents()
        }
    }
}
