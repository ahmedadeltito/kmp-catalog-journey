package com.ahmedadeltito.catalog.data.remote.mapper

import com.ahmedadeltito.catalog.data.remote.dto.ProductDto
import com.ahmedadeltito.catalog.domain.error.DomainError
import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId

/**
 * DTO → Domain translation. This is the one and only place we make peace with the loose,
 * possibly-broken shape the network can return.
 *
 * Rules:
 *  - Missing required fields → treat as a `Parsing` failure. Do NOT silently fake them.
 *  - Missing optional fields → apply sensible defaults, documented here so nobody has to guess.
 */
object ProductMapper {

    fun ProductDto.toDomainOrNull(): Product? {
        val safeId = id ?: return null
        val safeName = name ?: return null
        return try {
            Product(
                id = ProductId(safeId),
                name = safeName,
                description = description.orEmpty(),
                priceCents = priceCents ?: 0L,
                currency = currency ?: "USD",
                imageUrl = imageUrl?.takeIf { it.isNotBlank() },
                inStock = inStock ?: true,
                rating = (rating ?: 0.0).coerceIn(0.0, 5.0),
                category = category?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: "uncategorised",
                stockCount = stockCount?.takeIf { it >= 0 }
            )
        } catch (e: IllegalArgumentException) {
            // Blank id triggers ProductId.init require(). Treat as a bad row and drop it from the list.
            null
        }
    }

    fun ProductDto.toDomain(): Product = toDomainOrNull() ?: throw DomainError.Parsing
}
