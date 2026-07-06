package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.SyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Pure-Kotlin [FavoriteCache] backed by a Map<ProductId, SyncState>. Semantically equivalent
 * to [com.ahmedadeltito.catalog.storage.impl.RoomFavoriteCache] — the `FavoriteCacheContract`
 * tests confirm behavioural parity.
 *
 * The `state` per entry captures the local intent about whether the server has ack'd the
 * favorite yet — same shape the Room impl persists in a `syncState` column.
 */
class InMemoryFavoriteCache : FavoriteCache {

    private val entries = MutableStateFlow<Map<ProductId, SyncState>>(emptyMap())
    private val writeLock = Mutex()

    override fun observeFavorites(): Flow<Set<ProductId>> =
        entries.map { it.keys }.distinctUntilChanged()

    override fun observeIsFavorite(id: ProductId): Flow<Boolean> =
        entries.map { id in it }.distinctUntilChanged()

    override fun observePending(): Flow<Set<ProductId>> =
        entries.map { snapshot ->
            snapshot.entries.filter { it.value == SyncState.Pending }.map { it.key }.toSet()
        }.distinctUntilChanged()

    override suspend fun snapshot(): Set<ProductId> = entries.value.keys

    override suspend fun add(id: ProductId, state: SyncState) {
        writeLock.withLock {
            entries.value = entries.value + (id to state)
        }
    }

    override suspend fun remove(id: ProductId) {
        writeLock.withLock {
            entries.value = entries.value - id
        }
    }

    override suspend fun markSynced(id: ProductId) {
        writeLock.withLock {
            val current = entries.value
            if (id in current) {
                entries.value = current + (id to SyncState.Synced)
            }
        }
    }

    override suspend fun clear() {
        writeLock.withLock {
            entries.value = emptyMap()
        }
    }
}
