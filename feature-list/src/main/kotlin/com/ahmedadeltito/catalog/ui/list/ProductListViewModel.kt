package com.ahmedadeltito.catalog.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.usecase.ListProductsUseCase
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UDF ViewModel for the Product List screen.
 *
 *   Intent  ──►  ViewModel  ──►  UseCase  ──►  Repository
 *      ▲                         │
 *      └──── UiState ────────────┘
 *
 * The ViewModel:
 *  - Owns `_state: MutableStateFlow<UiState>` — the single source of truth.
 *  - Exposes `state: StateFlow<UiState>` for the screen to collect.
 *  - Handles intents in `onIntent(...)` — every state change happens here.
 *  - Emits one-shot navigation via `_navEvents` (Channel, not StateFlow — nav is a fact, not a state).
 */
class ProductListViewModel @Inject constructor(
    private val listProducts: ListProductsUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<ProductListUiState>(ProductListUiState.Loading)
    val state: StateFlow<ProductListUiState> = _state.asStateFlow()

    private val _navEvents = Channel<ProductListNavEvent>(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navEvents = _navEvents.receiveAsFlow()

    init {
        loadProducts()
    }

    fun onIntent(intent: ProductListUiIntent) {
        when (intent) {
            ProductListUiIntent.Refresh -> loadProducts(isRefresh = true)
            ProductListUiIntent.Retry -> loadProducts()
            is ProductListUiIntent.OpenProduct -> _navEvents.trySend(
                ProductListNavEvent.NavigateToDetail(intent.id)
            )
        }
    }

    private fun loadProducts(isRefresh: Boolean = false) {
        // On a refresh from a Loaded state, keep the current items visible with a spinner overlay
        // instead of blanking the screen back to Loading. Better UX + less flicker.
        _state.value = when (val current = _state.value) {
            is ProductListUiState.Loaded -> if (isRefresh) current.copy(isRefreshing = true) else ProductListUiState.Loading
            else -> ProductListUiState.Loading
        }

        viewModelScope.launch {
            _state.value = try {
                val products = listProducts()
                if (products.isEmpty()) ProductListUiState.Empty
                else ProductListUiState.Loaded(products = products, isRefreshing = false)
            } catch (e: DomainError) {
                ProductListUiState.Error(
                    message = e.toUserMessage(),
                    canRetry = e !is DomainError.NotFound
                )
            }
        }
    }
}

private fun DomainError.toUserMessage(): String = when (this) {
    DomainError.Network -> "Check your connection and try again."
    DomainError.Server -> "Something went wrong on our side. Try again in a moment."
    DomainError.NotFound -> "The products collection is missing on the server."
    DomainError.Parsing -> "We received data we could not understand."
    is DomainError.Unknown -> "Something unexpected happened."
}
