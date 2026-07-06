package com.ahmedadeltito.catalog.storage.impl.mapper

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.impl.db.ProductEntity

/**
 * Product ↔ ProductEntity mapping.
 *
 * The mapping lives inside :storage-impl so the domain module never has to know Room exists.
 * When Week 6 adds a SQLDelight-backed :storage-impl-kmp, its mappers translate to and from
 * the same domain [Product] — the domain layer sees the same shape regardless of which
 * storage adapter is wired.
 */

internal fun ProductEntity.toDomain(): Product = Product(
    id = ProductId(id),
    name = name,
    description = description,
    priceCents = priceCents,
    currency = currency,
    imageUrl = imageUrl,
    inStock = inStock,
    rating = rating,
    category = category,
    stockCount = stockCount
)

internal fun Product.toEntity(cachedAt: Long): ProductEntity = ProductEntity(
    id = id.value,
    name = name,
    description = description,
    priceCents = priceCents,
    currency = currency,
    imageUrl = imageUrl,
    inStock = inStock,
    rating = rating,
    category = category,
    stockCount = stockCount,
    cachedAt = cachedAt
)
