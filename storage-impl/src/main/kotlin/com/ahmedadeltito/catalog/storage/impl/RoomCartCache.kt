package com.ahmedadeltito.catalog.storage.impl

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.CartCache
import com.ahmedadeltito.catalog.storage.api.CartLine
import com.ahmedadeltito.catalog.storage.impl.db.CartDao
import com.ahmedadeltito.catalog.storage.impl.db.CartEntity
import com.ahmedadeltito.catalog.storage.impl.mapper.toDomain
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [CartCache].
 *
 * Mirrors the shape of [RoomProductCache]/[RoomFavoriteCache]: DAO gives us a `Flow`,
 * we map entities → domain and `distinctUntilChanged()` deduplicates. Every mutation is a
 * `suspend fun` that Room routes onto the IO dispatcher for us.
 *
 * The DAO's `increment(id, delta, updatedAt)` is a `@Transaction` so simultaneous +/- taps
 * on the same product don't lose writes. Everything else is a single-statement upsert or
 * delete — no transaction needed.
 */
class RoomCartCache(
    private val dao: CartDao,
    private val clock: Clock
) : CartCache {

    override fun observeLines(): Flow<List<CartLine>> =
        dao.observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()

    override suspend fun snapshot(): List<CartLine> =
        dao.snapshot().map { it.toDomain() }

    override suspend fun increment(productId: ProductId, delta: Int) {
        dao.increment(id = productId.value, delta = delta, updatedAt = clock.nowMillis())
    }

    override suspend fun setQuantity(productId: ProductId, quantity: Int) {
        if (quantity <= 0) {
            dao.deleteById(productId.value)
        } else {
            dao.upsert(
                CartEntity(
                    productId = productId.value,
                    quantity = quantity,
                    updatedAt = clock.nowMillis()
                )
            )
        }
    }

    override suspend fun remove(productId: ProductId) {
        dao.deleteById(productId.value)
    }

    override suspend fun clear() {
        dao.clear()
    }
}
