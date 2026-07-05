package com.ahmedadeltito.catalog.ui.search

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.search.SortStrategy

/**
 * Same four canonical shapes as the List screen — Idle (instead of the auto-loading state) /
 * Loading / Loaded / Error — plus one extra: `NoMatches` when a valid query returned zero rows.
 * "No matches for 'xyz'" is a very different UX from "Search something" (Idle) — sealed states
 * make that explicit.
 *
 * `activeSort` lives on every non-error state so the sort chip is always in sync with what the
 * user picked, regardless of what state the results are in.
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
        val products: List<Product>,
        val queryEcho: String,
        override val activeSort: SortStrategy
    ) : SearchUiState

    /** A query succeeded but returned nothing. `queryEcho` is what we tell the user we searched for. */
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
