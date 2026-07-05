package com.ahmedadeltito.catalog.domain.search

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SearchQueryFactoryTest {

    @Test
    fun `empty string returns Empty`() {
        assertThat(SearchQueryFactory.from("")).isEqualTo(SearchQuery.Empty)
    }

    @Test
    fun `whitespace-only string returns Empty`() {
        assertThat(SearchQueryFactory.from("   ")).isEqualTo(SearchQuery.Empty)
        assertThat(SearchQueryFactory.from("\t\n")).isEqualTo(SearchQuery.Empty)
    }

    @Test
    fun `plain input returns FreeText trimmed`() {
        assertThat(SearchQueryFactory.from("  widgets pro  "))
            .isEqualTo(SearchQuery.FreeText("widgets pro"))
    }

    @Test
    fun `category prefix returns Category with normalised value`() {
        assertThat(SearchQueryFactory.from("category:kitchen"))
            .isEqualTo(SearchQuery.Category("kitchen"))
    }

    @Test
    fun `category prefix is case-insensitive and trims value`() {
        assertThat(SearchQueryFactory.from("CATEGORY: Kitchen "))
            .isEqualTo(SearchQuery.Category("kitchen"))
    }

    @Test
    fun `malformed category with no value returns Empty`() {
        assertThat(SearchQueryFactory.from("category:")).isEqualTo(SearchQuery.Empty)
        assertThat(SearchQueryFactory.from("category:   ")).isEqualTo(SearchQuery.Empty)
    }

    @Test
    fun `text containing category prefix in middle is FreeText not Category`() {
        // Guard against accidental substring matching.
        assertThat(SearchQueryFactory.from("mug category:kitchen"))
            .isEqualTo(SearchQuery.FreeText("mug category:kitchen"))
    }
}
