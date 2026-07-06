package com.ahmedadeltito.catalog.ui.cart

import app.cash.turbine.test
import com.ahmedadeltito.catalog.analytics.api.AnalyticsEvent
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.shared.ProductDisplayInfo
import com.ahmedadeltito.catalog.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/**
 * The Cart VM is the standard four-state list ViewModel — Loading / Empty / Loaded — plus
 * cross-cutting analytics for every mutation. Tests walk:
 *
 *   * Initial Loading → Empty / Loaded transitions.
 *   * `ChangeQuantity` and `Remove` fire the right analytics events with the right ids.
 *   * `OpenProduct` navigates and logs `ProductViewed`.
 *   * `Checkout` clears the repository and emits `CheckoutConfirmed`.
 *
 * Uses [FakeCartRepository] (in-memory) so nothing here touches Room, Retrofit, or Dagger.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val headphonesId = ProductId("prod-headphones-01")
    private val keyboardId = ProductId("prod-keyboard-01")

    private val headphonesInfo = ProductDisplayInfo(
        id = "prod-headphones-01",
        name = "Studio Headphones",
        priceCents = 29900,
        currency = "USD",
        imageUrl = null
    )
    private val keyboardInfo = ProductDisplayInfo(
        id = "prod-keyboard-01",
        name = "Mechanical Keyboard",
        priceCents = 12900,
        currency = "USD",
        imageUrl = null
    )

    private fun viewModelWith(
        cart: FakeCartRepository = FakeCartRepository(),
        analytics: RecordingAnalyticsSink = RecordingAnalyticsSink()
    ): CartViewModel = CartViewModel(cartRepository = cart, analytics = analytics)

    @Test
    fun `starts as Loading before first collection`() = runTest {
        val vm = viewModelWith()
        assertThat(vm.state.value).isEqualTo(CartUiState.Loading)
    }

    @Test
    fun `emits Empty when the cart is empty`() = runTest {
        val vm = viewModelWith()

        vm.state.test {
            assertThat(awaitItem()).isEqualTo(CartUiState.Loading)
            assertThat(awaitItem()).isEqualTo(CartUiState.Empty)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `emits Loaded with running total after seeding two lines`() = runTest {
        val cart = FakeCartRepository(
            products = mapOf(headphonesId to headphonesInfo, keyboardId to keyboardInfo)
        )
            .seedQuantity(headphonesId, 1)
            .seedQuantity(keyboardId, 2)
        val vm = viewModelWith(cart = cart)

        vm.state.test {
            assertThat(awaitItem()).isEqualTo(CartUiState.Loading)
            val loaded = awaitItem() as CartUiState.Loaded
            assertThat(loaded.snapshot.rows).hasSize(2)
            // 1 × 29900 + 2 × 12900 = 55700
            assertThat(loaded.snapshot.totalCents).isEqualTo(55700L)
            assertThat(loaded.snapshot.totalItemCount).isEqualTo(3)
            assertThat(loaded.snapshot.currency).isEqualTo("USD")
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `ChangeQuantity increments the line and logs a CartLineChanged analytics event`() =
        runTest {
            val cart = FakeCartRepository(products = mapOf(headphonesId to headphonesInfo))
                .seedQuantity(headphonesId, 1)
            val analytics = RecordingAnalyticsSink()
            val vm = viewModelWith(cart = cart, analytics = analytics)

            vm.state.test {
                assertThat(awaitItem()).isEqualTo(CartUiState.Loading)
                val initial = awaitItem() as CartUiState.Loaded
                assertThat(initial.snapshot.rows.single().quantity).isEqualTo(1)

                vm.onIntent(CartUiIntent.ChangeQuantity(headphonesId, delta = +1))

                val next = awaitItem() as CartUiState.Loaded
                assertThat(next.snapshot.rows.single().quantity).isEqualTo(2)
                cancelAndIgnoreRemainingEvents()
            }

            assertThat(analytics.events).containsExactly(
                AnalyticsEvent.CartLineChanged(
                    productId = headphonesId.value,
                    // VM logs a sentinel `-1` "post-write quantity unknown here" — the real
                    // signal is the presence + the productId, not the exact number.
                    newQuantity = -1
                )
            )
        }

    @Test
    fun `Remove deletes the line and logs quantity = 0`() = runTest {
        val cart = FakeCartRepository(products = mapOf(headphonesId to headphonesInfo))
            .seedQuantity(headphonesId, 3)
        val analytics = RecordingAnalyticsSink()
        val vm = viewModelWith(cart = cart, analytics = analytics)

        vm.state.test {
            assertThat(awaitItem()).isEqualTo(CartUiState.Loading)
            assertThat(awaitItem()).isInstanceOf(CartUiState.Loaded::class.java)

            vm.onIntent(CartUiIntent.Remove(headphonesId))

            assertThat(awaitItem()).isEqualTo(CartUiState.Empty)
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(analytics.events).containsExactly(
            AnalyticsEvent.CartLineChanged(productId = headphonesId.value, newQuantity = 0)
        )
    }

    @Test
    fun `OpenProduct emits a NavigateToDetail event and logs ProductViewed`() = runTest {
        val analytics = RecordingAnalyticsSink()
        val vm = viewModelWith(analytics = analytics)

        vm.navEvents.test {
            vm.onIntent(CartUiIntent.OpenProduct(headphonesId))
            assertThat(awaitItem()).isEqualTo(CartNavEvent.NavigateToDetail(headphonesId))
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(analytics.events).contains(
            AnalyticsEvent.ProductViewed(productId = headphonesId.value)
        )
    }

    @Test
    fun `Checkout clears the cart and emits CheckoutConfirmed`() = runTest {
        val cart = FakeCartRepository(products = mapOf(headphonesId to headphonesInfo))
            .seedQuantity(headphonesId, 1)
        val vm = viewModelWith(cart = cart)

        vm.navEvents.test {
            vm.onIntent(CartUiIntent.Checkout)
            assertThat(awaitItem()).isEqualTo(CartNavEvent.CheckoutConfirmed)
            cancelAndIgnoreRemainingEvents()
        }

        assertThat(cart.clearCallCount).isEqualTo(1)
    }

    @Test
    fun `renders line placeholder when product display info is missing`() = runTest {
        // Seed a cart quantity for a product NOT in the products map — simulates a product
        // that was retired from the catalog after the user added it.
        val cart = FakeCartRepository(products = emptyMap())
            .seedQuantity(headphonesId, 1)
        val vm = viewModelWith(cart = cart)

        vm.state.test {
            assertThat(awaitItem()).isEqualTo(CartUiState.Loading)
            val loaded = awaitItem() as CartUiState.Loaded
            val row = loaded.snapshot.rows.single()
            assertThat(row.product).isNull()
            assertThat(row.lineTotalCents).isEqualTo(0L)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
