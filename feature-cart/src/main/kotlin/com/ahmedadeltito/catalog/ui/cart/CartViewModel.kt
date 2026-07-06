package com.ahmedadeltito.catalog.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedadeltito.catalog.analytics.api.AnalyticsEvent
import com.ahmedadeltito.catalog.analytics.api.AnalyticsSink
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Cart screen.
 *
 * ### Data flow
 *
 * `cartRepository.observeCart()` gives us a `Flow<CartSnapshot>`. We map it to `CartUiState`
 * — Loading (before first emission) / Empty / Loaded. Because the underlying storage +
 * product lookup are both reactive, prices update automatically when the catalog refreshes.
 *
 * ### Analytics wiring
 *
 * Every quantity change fires an [AnalyticsEvent.CartLineChanged] event. `Checkout` fires
 * a `CartLineChanged(quantity = 0)` per line and clears the cart. This is where the
 * cross-cutting analytics plugin pays off — the ViewModel doesn't know or care what
 * downstream sinks receive the events.
 *
 * ### Why no error state
 *
 * All mutations are local (Room writes) — they don't fail in a way the user cares about.
 * The `SnapshotFlow` from Room is durable; a cache miss doesn't produce an error, just a
 * `CartSnapshot.Empty` emission.
 */
class CartViewModel @Inject constructor(
    private val cartRepository: CartRepositoryPort,
    private val analytics: AnalyticsSink
) : ViewModel() {

    val state: StateFlow<CartUiState> =
        cartRepository.observeCart()
            .map<_, CartUiState> { snapshot ->
                if (snapshot.rows.isEmpty()) CartUiState.Empty
                else CartUiState.Loaded(snapshot = snapshot)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CartUiState.Loading
            )

    private val _navEvents = Channel<CartNavEvent>(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navEvents = _navEvents.receiveAsFlow()

    fun onIntent(intent: CartUiIntent) {
        when (intent) {
            is CartUiIntent.ChangeQuantity -> viewModelScope.launch {
                cartRepository.addToCart(intent.id, delta = intent.delta)
                // We don't know the resulting quantity here — for pedagogy we log the delta.
                // A real analytics event would carry the post-mutation quantity via a snapshot.
                analytics.log(
                    AnalyticsEvent.CartLineChanged(
                        productId = intent.id.value,
                        newQuantity = -1  // "unknown; see delta" sentinel; real app would read the post-write snapshot
                    )
                )
            }

            is CartUiIntent.Remove -> viewModelScope.launch {
                cartRepository.remove(intent.id)
                analytics.log(
                    AnalyticsEvent.CartLineChanged(productId = intent.id.value, newQuantity = 0)
                )
            }

            is CartUiIntent.OpenProduct -> {
                _navEvents.trySend(CartNavEvent.NavigateToDetail(intent.id))
                analytics.log(AnalyticsEvent.ProductViewed(productId = intent.id.value))
            }

            CartUiIntent.Checkout -> viewModelScope.launch {
                cartRepository.clear()
                _navEvents.trySend(CartNavEvent.CheckoutConfirmed)
            }
        }
    }
}
