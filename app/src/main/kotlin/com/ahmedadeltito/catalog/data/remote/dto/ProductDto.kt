package com.ahmedadeltito.catalog.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Wire-format shape returned by restdb.io. Everything is nullable / string because we do not
 * trust the server to keep its schema stable across weeks. Validation and defaulting happens
 * exactly once — in `ProductMapper.toDomain()`.
 *
 * Restdb assigns the record id in `_id`. If we later add a stable business id in the collection
 * we can start honouring `code`/`sku` instead without touching the domain layer.
 */
@JsonClass(generateAdapter = true)
data class ProductDto(
    @Json(name = "_id") val id: String?,
    @Json(name = "name") val name: String?,
    @Json(name = "description") val description: String?,
    @Json(name = "priceCents") val priceCents: Long?,
    @Json(name = "currency") val currency: String?,
    @Json(name = "imageUrl") val imageUrl: String?,
    @Json(name = "inStock") val inStock: Boolean?,
    @Json(name = "rating") val rating: Double?,
    @Json(name = "category") val category: String?,
    @Json(name = "stockCount") val stockCount: Int?
)
