package com.ahmedadeltito.catalog.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.usecase.ObserveProductDetailUseCase
import com.ahmedadeltito.catalog.domain.usecase.RefreshProductUseCase
import com.ahmedadeltito.catalog.domain.usecase.ToggleFavoriteUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Offline-first detail ViewModel (Week 4).
 *
 * ### Same shape as Week 3B, with a reactive twist
 *
 * `@AssistedInject` still takes the runtime `rawProductId`. Dagger builds the injected
 * dependencies and generates a factory ([Factory]) that takes the runtime String.
 *
 * Underneath, the VM:
 *   1. Observes the combined product + favorite flow for this id.
 *   2. Fires `refreshProduct(id)` on init and Retry — one-shot, updates the cache, observers
 *      pick up the new emission automatically.
 *   3. Delegates `ToggleFavorite` to the toggle use case — same fire-and-forget pattern as
 *      the list screen. The heart in the top bar re-renders instantly because the cache
 *      re-emits.
 *
 * ### Why the assisted param is `String`, not `ProductId`
 *
 * `ProductId` is a Kotlin `value class`. Kotlin mangles JVM method names of functions that
 * take value-class parameters (e.g. `create-tXYcb70(String)`), and Dagger's
 * `@AssistedFactory` codegen can't emit an override for a mangled name. So the factory
 * boundary uses a plain `String` (which is what nav args carry anyway) and this VM wraps it
 * into a `ProductId` immediately.
 */
class ProductDetailViewModel @AssistedInject constructor(
    @Assisted rawProductId: String,
    private val observeProductDetail: ObserveProductDetailUseCase,
    private val refreshProduct: RefreshProductUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase
) : ViewModel() {

    private val productId: ProductId = ProductId(rawProductId)

    @AssistedFactory
    interface Factory {
        fun create(rawProductId: String): ProductDetailViewModel
    }

    private val _state = MutableStateFlow<ProductDetailUiState>(ProductDetailUiState.Loading)
    val state: StateFlow<ProductDetailUiState> = _state.asStateFlow()

    private val _navEvents = Channel<ProductDetailNavEvent>(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navEvents = _navEvents.receiveAsFlow()

    init {
        observeCache()
        refresh(userInitiated = false)
    }

    fun onIntent(intent: ProductDetailUiIntent) {
        when (intent) {
            ProductDetailUiIntent.Retry -> refresh(userInitiated = true)
            ProductDetailUiIntent.Back -> _navEvents.trySend(ProductDetailNavEvent.PopBack)
            ProductDetailUiIntent.ToggleFavorite -> viewModelScope.launch {
                toggleFavorite(productId)
            }
        }
    }

    private fun observeCache() {
        viewModelScope.launch {
            observeProductDetail(productId).collect { item ->
                _state.update { current ->
                    when {
                        item != null -> when (current) {
                            is ProductDetailUiState.Loaded -> current.copy(item = item)
                            else -> ProductDetailUiState.Loaded(item = item, isRefreshing = false)
                        }
                        current is ProductDetailUiState.Loading -> current
                        current is ProductDetailUiState.Error -> current
                        else -> current
                    }
                }
            }
        }
    }

    private fun refresh(userInitiated: Boolean) {
        _state.update { current ->
            when (current) {
                is ProductDetailUiState.Loaded ->
                    if (userInitiated) current.copy(isRefreshing = true) else current
                else -> ProductDetailUiState.Loading
            }
        }

        viewModelScope.launch {
            try {
                refreshProduct(productId)
                _state.update { current ->
                    when (current) {
                        is ProductDetailUiState.Loaded -> current.copy(isRefreshing = false)
                        else -> current
                    }
                }
            } catch (e: DomainError) {
                _state.update { current ->
                    when (current) {
                        is ProductDetailUiState.Loaded -> current.copy(isRefreshing = false)
                        else -> ProductDetailUiState.Error(
                            message = e.toUserMessage(),
                            canRetry = e !is DomainError.NotFound
                        )
                    }
                }
            }
        }
    }
}

private fun DomainError.toUserMessage(): String = when (this) {
    DomainError.Network -> "Check your connection and try again."
    DomainError.Server -> "Something went wrong on our side. Try again in a moment."
    DomainError.NotFound -> "This product no longer exists."
    DomainError.Parsing -> "We received data we could not understand."
    is DomainError.Unknown -> "Something unexpected happened."
}
