package com.ahmedadeltito.catalog.data.remote.mapper

import com.ahmedadeltito.catalog.data.remote.dto.ProductDto
import com.ahmedadeltito.catalog.data.remote.mapper.ProductMapper.toDomain
import com.ahmedadeltito.catalog.data.remote.mapper.ProductMapper.toDomainOrNull
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ProductMapperTest {

    private val goodDto = ProductDto(
        id = "prod-1",
        name = "Studio Headphones",
        description = "Over-ear reference monitors.",
        priceCents = 29900,
        currency = "USD",
        imageUrl = "https://example.com/img/headphones.jpg",
        inStock = true
    )

    @Test
    fun `maps a well-formed dto to domain`() {
        val product = goodDto.toDomain()

        assertThat(product.id.value).isEqualTo("prod-1")
        assertThat(product.name).isEqualTo("Studio Headphones")
        assertThat(product.priceCents).isEqualTo(29900)
        assertThat(product.currency).isEqualTo("USD")
        assertThat(product.imageUrl).isEqualTo("https://example.com/img/headphones.jpg")
        assertThat(product.inStock).isTrue()
    }

    @Test
    fun `applies default values for optional fields`() {
        val partial = goodDto.copy(
            description = null,
            priceCents = null,
            currency = null,
            imageUrl = null,
            inStock = null
        )

        val product = partial.toDomain()

        assertThat(product.description).isEmpty()
        assertThat(product.priceCents).isEqualTo(0L)
        assertThat(product.currency).isEqualTo("USD")
        assertThat(product.imageUrl).isNull()
        assertThat(product.inStock).isTrue()
    }

    @Test
    fun `treats blank imageUrl as null`() {
        val product = goodDto.copy(imageUrl = "   ").toDomain()
        assertThat(product.imageUrl).isNull()
    }

    @Test
    fun `toDomainOrNull returns null when id is missing`() {
        assertThat(goodDto.copy(id = null).toDomainOrNull()).isNull()
    }

    @Test
    fun `toDomainOrNull returns null when id is blank`() {
        assertThat(goodDto.copy(id = "  ").toDomainOrNull()).isNull()
    }

    @Test
    fun `toDomainOrNull returns null when name is missing`() {
        assertThat(goodDto.copy(name = null).toDomainOrNull()).isNull()
    }

    @Test
    fun `toDomain throws Parsing when required fields are missing`() {
        val error = runCatching { goodDto.copy(id = null).toDomain() }.exceptionOrNull()
        assertThat(error).isEqualTo(DomainError.Parsing)
    }
}
