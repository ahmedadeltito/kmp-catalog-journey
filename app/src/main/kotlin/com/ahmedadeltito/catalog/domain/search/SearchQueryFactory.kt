package com.ahmedadeltito.catalog.domain.search

/**
 * Factory pattern — one place that turns raw user text into a typed [SearchQuery].
 *
 * Grammar (evolves over time — Week 4 will add `price:<n>-<n>` etc.):
 *   ""                     → Empty
 *   "   "                  → Empty  (whitespace is not input)
 *   "category:kitchen"     → Category("kitchen")
 *   "CATEGORY:  Kitchen "  → Category("kitchen")  (prefix is case-insensitive, value normalised)
 *   "category:"            → Empty  (malformed — no value)
 *   "widgets"              → FreeText("widgets")
 *   "  widgets pro  "      → FreeText("widgets pro")  (trimmed but internal whitespace kept)
 *
 * Keeping this in one class means the Search screen doesn't parse anything, the ViewModel doesn't
 * parse anything, and the use case takes a [SearchQuery] not a `String`. Every layer above the
 * factory works with the strong-typed shape.
 */
object SearchQueryFactory {

    private const val CATEGORY_PREFIX = "category:"

    fun from(rawInput: String): SearchQuery {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return SearchQuery.Empty

        val lower = trimmed.lowercase()
        if (lower.startsWith(CATEGORY_PREFIX)) {
            val value = trimmed.substring(CATEGORY_PREFIX.length).trim().lowercase()
            return if (value.isEmpty()) SearchQuery.Empty else SearchQuery.Category(value)
        }

        return SearchQuery.FreeText(trimmed)
    }
}
