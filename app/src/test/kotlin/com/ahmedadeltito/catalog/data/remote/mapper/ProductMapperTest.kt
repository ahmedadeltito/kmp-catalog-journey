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
        inStock = true,
        rating = 4.7,
        category = "Electronics",
        stockCount = 12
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
            inStock = null,
            rating = null,
            category = null,
            stockCount = null
        )

        val product = partial.toDomain()

        assertThat(product.description).isEmpty()
        assertThat(product.priceCents).isEqualTo(0L)
        assertThat(product.currency).isEqualTo("USD")
        assertThat(product.imageUrl).isNull()
        assertThat(product.inStock).isTrue()
        assertThat(product.rating).isEqualTo(0.0)
        assertThat(product.category).isEqualTo("uncategorised")
        assertThat(product.stockCount).isNull()
    }

    @Test
    fun `normalises category to lowercase trimmed`() {
        assertThat(goodDto.copy(category = "  ELECTRONICS  ").toDomain().category)
            .isEqualTo("electronics")
        assertThat(goodDto.copy(category = "").toDomain().category)
            .isEqualTo("uncategorised")
    }

    @Test
    fun `clamps rating into the 0 to 5 range`() {
        assertThat(goodDto.copy(rating = -1.0).toDomain().rating).isEqualTo(0.0)
        assertThat(goodDto.copy(rating = 7.5).toDomain().rating).isEqualTo(5.0)
        assertThat(goodDto.copy(rating = 3.4).toDomain().rating).isEqualTo(3.4)
    }

    @Test
    fun `treats negative stockCount as null (schema noise)`() {
        assertThat(goodDto.copy(stockCount = -3).toDomain().stockCount).isNull()
        assertThat(goodDto.copy(stockCount = 0).toDomain().stockCount).isEqualTo(0)
        assertThat(goodDto.copy(stockCount = 42).toDomain().stockCount).isEqualTo(42)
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
