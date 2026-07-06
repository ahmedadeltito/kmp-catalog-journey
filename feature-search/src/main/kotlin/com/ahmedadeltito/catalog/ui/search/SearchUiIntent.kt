package com.ahmedadeltito.catalog.ui.search

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.search.SortStrategy

sealed interface SearchUiIntent {

    /** User typed something. The ViewModel debounces + parses via SearchQueryFactory. */
    data class QueryChanged(val rawInput: String) : SearchUiIntent

    /** User picked a new sort chip. */
    data class SortSelected(val sort: SortStrategy) : SearchUiIntent

    /** Retry after an error. */
    data object Retry : SearchUiIntent

    /** Row tapped — navigate to detail. */
    data class OpenProduct(val id: ProductId) : SearchUiIntent

    /** Heart tapped on a search result — fire-and-forget favorite toggle. */
    data class ToggleFavorite(val id: ProductId) : SearchUiIntent
}
