package com.ahmedadeltito.catalog.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.usecase.ObserveProductListUseCase
import com.ahmedadeltito.catalog.domain.usecase.RefreshProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Offline-first UDF ViewModel for the Product List screen (Week 4).
 *
 * ### Two independent update sources
 *
 * The state has two feeders that write to it:
 *
 *   1. **Cache observation** — a long-lived collector on `observeProductList()`. Whenever
 *      Room mutates (from a refresh, a favorite tap, a background sync completing), this
 *      re-emits and updates the visible items. Runs for the whole VM lifetime.
 *
 *   2. **Refresh triggers** — `init { refresh() }` on cold start, plus the user's Refresh
 *      intent. These are one-shot suspend calls whose sole job is to update the cache.
 *      Observers pick up the resulting change automatically — the refresh itself doesn't
 *      set state directly, it just adjusts `isRefreshing` and `Error` visibility.
 *
 * ### State machine
 *
 *       Loading       ← initial. Cache hasn't emitted yet, refresh not done.
 *          │
 *          ├──► Loaded (items)              ← cache emitted non-empty (or refresh succeeded)
 *          │       │
 *          │       ├──► Loaded (isRefreshing=true)   ← Refresh intent while data is visible
 *          │       └──► Loaded (isRefreshing=false)  ← Refresh done
 *          │
 *          ├──► Empty                       ← cache emitted an empty list
 *          │
 *          └──► Error                       ← refresh failed AND cache is empty
 *
 * If refresh fails while we have stale-but-usable data, we stay in Loaded (with
 * `isRefreshing=false`) rather than blanking to Error. Future improvement: emit a
 * user-facing error event to a snackbar.
 */
class ProductListViewModel @Inject constructor(
    private val observeProductList: ObserveProductListUseCase,
    private val refreshProducts: RefreshProductsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<ProductListUiState>(ProductListUiState.Loading)
    val state: StateFlow<ProductListUiState> = _state.asStateFlow()

    private val _navEvents = Channel<ProductListNavEvent>(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navEvents = _navEvents.receiveAsFlow()

    init {
        observeCache()
        refresh(userInitiated = false)
    }

    fun onIntent(intent: ProductListUiIntent) {
        when (intent) {
            ProductListUiIntent.Refresh -> refresh(userInitiated = true)
            ProductListUiIntent.Retry -> refresh(userInitiated = false)
            is ProductListUiIntent.OpenProduct -> _navEvents.trySend(
                ProductListNavEvent.NavigateToDetail(intent.id)
            )
            is ProductListUiIntent.ToggleFavorite -> viewModelScope.launch {
                toggleFavorite(intent.id)
            }
        }
    }

    /**
     * Long-lived collector. Runs for the whole ViewModel lifetime — never cancelled between
     * refreshes. That's the point: the cache is our source of truth, and this pipe keeps the
     * screen in sync with it.
     */
    private fun observeCache() {
        viewModelScope.launch {
            observeProductList().collect { items ->
                _state.update { current ->
                    when {
                        items.isNotEmpty() -> when (current) {
                            is ProductListUiState.Loaded -> current.copy(items = items)
                            else -> ProductListUiState.Loaded(items = items, isRefreshing = false)
                        }
                        // Empty cache: only switch to Empty if we're not still on first-load.
                        // Otherwise we'd flip Loading → Empty → Loaded during a cold start.
                        current is ProductListUiState.Loading -> current
                        current is ProductListUiState.Error -> current
                        else -> ProductListUiState.Empty
                    }
                }
            }
        }
    }

    /**
     * Kick off a network refresh. If `userInitiated`, marks the current Loaded state as
     * refreshing so the UI can show a subtle indicator without blanking to a spinner.
     */
    private fun refresh(userInitiated: Boolean) {
        _state.update { current ->
            when (current) {
                is ProductListUiState.Loaded ->
                    if (userInitiated) current.copy(isRefreshing = true) else current
                ProductListUiState.Loading, ProductListUiState.Empty,
                is ProductListUiState.Error -> ProductListUiState.Loading
            }
        }

        viewModelScope.launch {
            try {
                refreshProducts()
                _state.update { current ->
                    when (current) {
                        is ProductListUiState.Loaded -> current.copy(isRefreshing = false)
                        // Refresh done and cache is still empty → nothing to show, safely Empty.
                        ProductListUiState.Loading -> ProductListUiState.Empty
                        else -> current
                    }
                }
            } catch (e: DomainError) {
                _state.update { current ->
                    when (current) {
                        // Stale-but-usable data on screen → keep it, drop the refresh badge.
                        is ProductListUiState.Loaded -> current.copy(isRefreshing = false)
                        // No cached data → we have nothing to show but the error.
                        else -> ProductListUiState.Error(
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
    DomainError.NotFound -> "The products collection is missing on the server."
    DomainError.Parsing -> "We received data we could not understand."
    is DomainError.Unknown -> "Something unexpected happened."
}
