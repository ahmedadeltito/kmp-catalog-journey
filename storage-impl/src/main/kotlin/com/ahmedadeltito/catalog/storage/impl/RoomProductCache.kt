package com.ahmedadeltito.catalog.storage.impl

import com.ahmedadeltito.catalog.domain.model.Product
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.ProductCache
import com.ahmedadeltito.catalog.storage.impl.db.ProductDao
import com.ahmedadeltito.catalog.storage.impl.mapper.toDomain
import com.ahmedadeltito.catalog.storage.impl.mapper.toEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Room-backed implementation of [ProductCache].
 *
 * ### The reactive pipeline
 *
 * Room's `@Query`-returning-`Flow<T>` is the piece of magic that makes offline-first cheap.
 * When [replaceAll] or [upsert] mutates a row, Room notifies every active `Flow` observer on
 * that table. `distinctUntilChanged()` ensures we don't emit identical successive lists
 * (Room can trigger a re-query even when the actual data hasn't changed — this deduplicates).
 *
 * ### Why `@Singleton`
 *
 * Room `Database` instances are heavy (open a SQLite file handle). We want one per process,
 * so both the database and every DAO/cache-around-it are `@Singleton`. See [StorageModule].
 */
@Singleton
class RoomProductCache @Inject constructor(
    private val dao: ProductDao,
    private val clock: Clock
) : ProductCache {

    override fun observeProducts(): Flow<List<Product>> =
        dao.observeAll()
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()

    override fun observeProduct(id: ProductId): Flow<Product?> =
        dao.observeById(id.value)
            .map { it?.toDomain() }
            .distinctUntilChanged()

    override suspend fun snapshot(): List<Product> =
        dao.snapshot().map { it.toDomain() }

    override suspend fun replaceAll(products: List<Product>) {
        val now = clock.nowMillis()
        dao.replaceAll(products.map { it.toEntity(cachedAt = now) })
    }

    override suspend fun upsert(product: Product) {
        dao.upsert(product.toEntity(cachedAt = clock.nowMillis()))
    }

    override suspend fun clear() {
        dao.clear()
    }
}
