package com.ahmedadeltito.catalog.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.search.SearchQuery
import com.ahmedadeltito.catalog.domain.search.SearchQueryFactory
import com.ahmedadeltito.catalog.domain.usecase.SearchProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * UDF ViewModel for the Search screen.
 *
 * Debounced query input (300 ms) via a `MutableSharedFlow<String>` piped through `.debounce()`
 * — keeps us from firing a search on every keystroke. Sort strategy as ViewModel state —
 * changing it re-runs the same query so favorite state stays fresh.
 *
 * ### Week 4 change
 *
 * Search results are `ProductListItem` (product + favorite state) rather than raw `Product`.
 * The use case does the combine internally. Sort selection now re-runs the search rather
 * than sorting in-place, because the sort strategy operates on `Product` and we want fresh
 * favorite state anyway.
 *
 * ### Dagger + defaults note (kept from Week 3B)
 *
 * The secondary `@Inject`-annotated constructor is what Dagger uses in production — it picks
 * the app-shipped defaults for `queryFactory` and `debounceMillis`. The primary constructor
 * with default values stays for tests that need a mock use case and a zero debounce.
 */
@OptIn(FlowPreview::class)
class SearchViewModel(
    private val searchProducts: SearchProductsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    private val queryFactory: SearchQueryFactory = SearchQueryFactory,
    private val debounceMillis: Long = 300L
) : ViewModel() {

    @Inject
    constructor(
        searchProducts: SearchProductsUseCase,
        toggleFavorite: ToggleFavoriteUseCase
    ) : this(
        searchProducts = searchProducts,
        toggleFavorite = toggleFavorite,
        queryFactory = SearchQueryFactory,
        debounceMillis = 300L
    )

    private val _state = MutableStateFlow<SearchUiState>(SearchUiState.Idle())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private val _navEvents = Channel<SearchNavEvent>(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navEvents = _navEvents.receiveAsFlow()

    private val rawInput = MutableSharedFlow<String>(
        replay = 1,
        extraBufferCapacity = 8,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    private var lastRawInput: String = ""

    init {
        viewModelScope.launch {
            rawInput
                .debounce(debounceMillis)
                .distinctUntilChanged()
                .collect { raw -> runSearch(raw) }
        }
    }

    fun onIntent(intent: SearchUiIntent) {
        when (intent) {
            is SearchUiIntent.QueryChanged -> {
                lastRawInput = intent.rawInput
                rawInput.tryEmit(intent.rawInput)
                if (intent.rawInput.isBlank()) {
                    _state.value = SearchUiState.Idle(activeSort = _state.value.activeSort)
                }
            }
            is SearchUiIntent.SortSelected -> {
                val prev = _state.value
                if (prev.activeSort.id == intent.sort.id) return
                _state.value = when (prev) {
                    is SearchUiState.Idle -> prev.copy(activeSort = intent.sort)
                    is SearchUiState.Loading -> prev.copy(activeSort = intent.sort)
                    is SearchUiState.Loaded -> SearchUiState.Loading(activeSort = intent.sort)
                    is SearchUiState.NoMatches -> prev.copy(activeSort = intent.sort)
                    is SearchUiState.Error -> prev.copy(activeSort = intent.sort)
                }
                if (prev is SearchUiState.Loaded && lastRawInput.isNotBlank()) {
                    runSearch(lastRawInput)
                }
            }
            SearchUiIntent.Retry -> runSearch(lastRawInput)
            is SearchUiIntent.OpenProduct -> _navEvents.trySend(
                SearchNavEvent.NavigateToDetail(intent.id)
            )
            is SearchUiIntent.ToggleFavorite -> viewModelScope.launch {
                toggleFavorite(intent.id)
                // Re-run search so the returned ProductListItem picks up the new favorite state.
                // A more sophisticated design would observe the favorites flow directly in the
                // ViewModel and combine with the last result set — deferred to Week 5.
                if (lastRawInput.isNotBlank()) runSearch(lastRawInput)
            }
        }
    }

    private fun runSearch(rawText: String) {
        val query = queryFactory.from(rawText)
        val sort = _state.value.activeSort
        if (query is SearchQuery.Empty) {
            _state.value = SearchUiState.Idle(activeSort = sort)
            return
        }
        _state.value = SearchUiState.Loading(activeSort = sort)

        viewModelScope.launch {
            _state.value = try {
                val results = searchProducts(query, sort)
                if (results.isEmpty()) {
                    SearchUiState.NoMatches(queryEcho = rawText.trim(), activeSort = sort)
                } else {
                    SearchUiState.Loaded(
                        items = results,
                        queryEcho = rawText.trim(),
                        activeSort = sort
                    )
                }
            } catch (e: DomainError) {
                SearchUiState.Error(
                    message = e.toUserMessage(),
                    canRetry = e.isRetryable(),
                    activeSort = sort
                )
            }
        }
    }
}

private fun DomainError.toUserMessage(): String = when (this) {
    DomainError.Network -> "Check your connection and try again."
    DomainError.Server -> "Something went wrong on our side. Try again in a moment."
    DomainError.NotFound -> "The products collection is unavailable."
    DomainError.Parsing -> "We received data we could not understand."
    is DomainError.Unknown -> "Something unexpected happened."
}

private fun DomainError.isRetryable(): Boolean = when (this) {
    DomainError.Network, DomainError.Server, DomainError.Parsing, is DomainError.Unknown -> true
    DomainError.NotFound -> false
}
