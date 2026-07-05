package com.ahmedadeltito.catalog.domain.search

/**
 * A typed representation of what the user asked for. Sealed so that every consumer must handle
 * every variant — the compiler tells us where to touch when a new query kind (e.g. price range,
 * combined filters) shows up in Week 4.
 *
 * The raw user text is parsed **once** by [SearchQueryFactory] — every other layer sees the
 * strong-typed shape.
 */
sealed interface SearchQuery {

    /** Empty input (blank string, whitespace only). The Search screen should render its Empty state. */
    data object Empty : SearchQuery

    /** Regular free-text search — matches product `name` and `description` case-insensitively. */
    data class FreeText(val text: String) : SearchQuery {
        init {
            require(text.isNotBlank()) { "FreeText query must not be blank" }
        }
    }

    /** Prefixed with `category:xxx` — filters by exact category match, no free-text component. */
    data class Category(val category: String) : SearchQuery {
        init {
            require(category.isNotBlank()) { "Category query must not be blank" }
        }
    }
}
