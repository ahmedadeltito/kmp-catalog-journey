package com.ahmedadeltito.catalog.storage.impl.mapper

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.CartLine
import com.ahmedadeltito.catalog.storage.impl.db.CartEntity

internal fun CartEntity.toDomain(): CartLine = CartLine(
    productId = ProductId(productId),
    quantity = quantity
)
