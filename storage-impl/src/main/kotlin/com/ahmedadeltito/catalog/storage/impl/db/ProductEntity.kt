package com.ahmedadeltito.catalog.storage.impl.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room row for a cached product.
 *
 * Deliberately does **not** implement or reference the domain [Product][com.ahmedadeltito.catalog.domain.model.Product]
 * type — DB rows and domain models are separate on purpose. The domain model is what business
 * code and UI consume; the entity is a persistence detail that can gain columns (schema
 * versions, sync timestamps) without leaking into the domain.
 *
 * `cachedAt` is a Unix ms timestamp of when the row was written. Enables TTL-based staleness
 * detection and "last synced N minutes ago" UI without extra tables.
 */
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val priceCents: Long,
    val currency: String,
    val imageUrl: String?,
    val inStock: Boolean,
    val rating: Double,
    val category: String,
    val stockCount: Int?,
    val cachedAt: Long
)
