package com.ahmedadeltito.catalog.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.usecase.GetProductUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Same UDF pattern as the list ViewModel — the productId is a construction-time parameter,
 * but unlike the list VM it isn't a value Dagger can figure out on its own: it comes from the
 * navigation arguments at runtime.
 *
 * That's the exact problem `@AssistedInject` solves. Dagger builds the injected
 * dependencies ([getProduct]) and generates a factory ([Factory]) that takes the runtime
 * argument. The navigation shell asks the factory for a VM with the specific product id it
 * pulled off the back stack.
 *
 * The alternative — dumping the id into SavedStateHandle and having the VM fish it out —
 * works but hides the contract. Making the id an explicit constructor parameter, then
 * requesting an assisted factory, keeps the VM's inputs visible and typed at the call site.
 *
 * ### Why the assisted param is `String`, not `ProductId`
 *
 * `ProductId` is a Kotlin `value class`. Kotlin mangles JVM method names of functions that
 * take value-class parameters (e.g. `create-tXYcb70(String)`), and Dagger's
 * `@AssistedFactory` codegen can't emit an override for a mangled name. So the factory
 * boundary uses a plain `String` (which is what nav args carry anyway) and this VM wraps it
 * into a `ProductId` immediately, keeping the domain-typed value everywhere it matters.
 */
class ProductDetailViewModel @AssistedInject constructor(
    @Assisted rawProductId: String,
    private val getProduct: GetProductUseCase
) : ViewModel() {

    private val productId: ProductId = ProductId(rawProductId)

    /**
     * Dagger generates the implementation. `AppComponent` exposes it via
     * `productDetailViewModelFactory()` and the nav layer calls `create(productId.value)`.
     */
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
