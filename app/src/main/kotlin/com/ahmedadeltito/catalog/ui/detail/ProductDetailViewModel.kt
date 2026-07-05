package com.ahmedadeltito.catalog.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.usecase.GetProductUseCase
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Same UDF pattern as the list ViewModel — the id is a construction-time parameter, provided by
 * the ViewModel factory (see `MainActivity.detailViewModelFactory`).
 */
class ProductDetailViewModel(
    private val productId: ProductId,
    private val getProduct: GetProductUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<ProductDetailUiState>(ProductDetailUiState.Loading)
    val state: StateFlow<ProductDetailUiState> = _state.asStateFlow()

    private val _navEvents = Channel<ProductDetailNavEvent>(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navEvents = _navEvents.receiveAsFlow()

    init {
        load()
    }

    fun onIntent(intent: ProductDetailUiIntent) {
        when (intent) {
            ProductDetailUiIntent.Retry -> load()
            ProductDetailUiIntent.Back -> _navEvents.trySend(ProductDetailNavEvent.PopBack)
        }
    }

    private fun load() {
        _state.value = ProductDetailUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                ProductDetailUiState.Loaded(getProduct(productId))
            } catch (e: DomainError) {
                ProductDetailUiState.Error(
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
    DomainError.NotFound -> "This product no longer exists."
    DomainError.Parsing -> "We received data we could not understand."
    is DomainError.Unknown -> "Something unexpected happened."
}
