package com.ahmedadeltito.catalog.domain.model

/**
 * Domain representation of a Product. Deliberately framework-free — no `@Serializable`, no
 * `@Entity`, no Compose types. Those concerns belong in the data and UI layers.
 *
 * The domain model is the shape the *business* cares about, not the shape a specific storage
 * technology or API happens to return.
 */
data class Product(
    val id: ProductId,
    val name: String,
    val description: String,
    val priceCents: Long,
    val currency: String,
    val imageUrl: String?,
    val inStock: Boolean,
    val rating: Double,          // 0.0 – 5.0, source of the ByRatingDesc sort strategy
    val category: String,        // normalised to lowercase for consistent comparison
    val stockCount: Int? = null  // nullable — restdb might not carry it; derived StockState degrades gracefully
)
