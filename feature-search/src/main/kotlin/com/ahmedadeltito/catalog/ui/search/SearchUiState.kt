package com.ahmedadeltito.catalog.ui.search

import com.ahmedadeltito.catalog.domain.model.ProductListItem
import com.ahmedadeltito.catalog.domain.search.SortStrategy

/**
 * Same four canonical shapes as the List screen — Idle (instead of the auto-loading state) /
 * Loading / Loaded / Error — plus one extra: `NoMatches` when a valid query returned zero rows.
 *
 * ### Week 4 note
 *
 * Results are `ProductListItem` (product + favorite state) rather than raw `Product` — same
 * as List. That's what lets the shared `ProductRow` composable render search results with the
 * heart icon in the correct filled/outlined state.
 *
 * `activeSort` lives on every non-error state so the sort chip is always in sync with what
 * the user picked, regardless of what state the results are in.
 */
sealed interface SearchUiState {

    val activeSort: SortStrategy

    /** No query yet — the "hero" state for a fresh Search screen. */
    data class Idle(
        override val activeSort: SortStrategy = SortStrategy.Default
    ) : SearchUiState

    /** A query is running. Existing results (if any) can be kept underneath a spinner. */
    data class Loading(
        override val activeSort: SortStrategy
    ) : SearchUiState

    /** A query succeeded with 1+ results. */
    data class Loaded(
        val items: List<ProductListItem>,
        val queryEcho: String,
        override val activeSort: SortStrategy
    ) : SearchUiState

    /** A query succeeded but returned nothing. */
    data class NoMatches(
        val queryEcho: String,
        override val activeSort: SortStrategy
    ) : SearchUiState

    /** A query failed. `canRetry` mirrors Week 1's convention — false for non-transient errors. */
    data class Error(
        val message: String,
        val canRetry: Boolean,
        override val activeSort: SortStrategy
    ) : SearchUiState
}
