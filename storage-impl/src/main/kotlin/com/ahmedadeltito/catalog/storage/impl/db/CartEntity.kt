package com.ahmedadeltito.catalog.storage.impl.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Row for a single cart line — keyed by product id, storing the quantity the user wants.
 *
 * ### Denormalised vs. joined
 *
 * We deliberately store only the [productId] and [quantity], not the display name / price /
 * image. Those are looked up at read time from `products` via the cross-feature
 * `ProductLookupPort` (Week 5). Denormalising would make cart rendering resilient to a
 * missing `products` row but at the cost of stale prices — the Week 4 reactive-cache design
 * treats the products table as the source of truth for anything display-related.
 *
 * ### `updatedAt` for future ordering
 *
 * The Cart screen currently doesn't sort by "most recently added", but tracking `updatedAt`
 * is free and enables a stable order in the UI (newest-on-top) without a schema migration.
 */
@Entity(tableName = "cart")
data class CartEntity(
    @PrimaryKey val productId: String,
    val quantity: Int,
    val updatedAt: Long
)
