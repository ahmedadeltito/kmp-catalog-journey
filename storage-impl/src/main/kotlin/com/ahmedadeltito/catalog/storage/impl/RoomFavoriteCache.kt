package com.ahmedadeltito.catalog.storage.impl

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.SyncState
import com.ahmedadeltito.catalog.storage.impl.db.FavoriteDao
import com.ahmedadeltito.catalog.storage.impl.mapper.favoriteEntity
import com.ahmedadeltito.catalog.storage.impl.mapper.toDomainId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [FavoriteCache].
 *
 * Singleton scoping comes from `:storage-plugin`'s `StorageModule` (Week 5 refactor);
 * this class is Dagger-free.
 */
class RoomFavoriteCache(
    private val dao: FavoriteDao,
    private val clock: Clock
) : FavoriteCache {

    override fun observeFavorites(): Flow<Set<ProductId>> =
        dao.observeAll()
            .map { rows -> rows.map { it.toDomainId() }.toSet() }
            .distinctUntilChanged()

    override fun observeIsFavorite(id: ProductId): Flow<Boolean> =
        dao.observeById(id.value)
            .map { it != null }
            .distinctUntilChanged()

    override fun observePending(): Flow<Set<ProductId>> =
        dao.observePending()
            .map { rows -> rows.map { it.toDomainId() }.toSet() }
            .distinctUntilChanged()

    override suspend fun snapshot(): Set<ProductId> =
        dao.snapshot().map { it.toDomainId() }.toSet()

    override suspend fun add(id: ProductId, state: SyncState) {
        dao.upsert(favoriteEntity(id, state, clock.nowMillis()))
    }

    override suspend fun remove(id: ProductId) {
        dao.deleteById(id.value)
    }

    override suspend fun markSynced(id: ProductId) {
        dao.setState(id.value, SyncState.Synced.name, clock.nowMillis())
    }

    override suspend fun clear() {
        dao.clear()
    }
}
