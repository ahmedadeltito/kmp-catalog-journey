package com.ahmedadeltito.catalog.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class ProductIdTest {

    @Test
    fun `wraps a non-blank string`() {
        val id = ProductId("prod-1")
        assertThat(id.value).isEqualTo("prod-1")
        assertThat(id.toString()).isEqualTo("prod-1")
    }

    @Test
    fun `rejects blank ids`() {
        assertThrows(IllegalArgumentException::class.java) { ProductId("") }
        assertThrows(IllegalArgumentException::class.java) { ProductId("   ") }
    }
}
