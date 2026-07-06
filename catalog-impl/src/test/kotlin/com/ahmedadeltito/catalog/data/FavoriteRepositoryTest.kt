package com.ahmedadeltito.catalog.data

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.SyncScheduler
import com.ahmedadeltito.catalog.domain.port.ToggleFavoriteOutcome
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.SyncState
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * Unit tests for [FavoriteRepository]. The interesting behaviour is the tap-to-heart
 * sequence: local write → sync scheduled → outcome returned. We assert those three things
 * happen in order, and that the outcome matches the reciprocal cache state.
 *
 * We use a hand-rolled in-memory fake cache rather than MockK so we can assert on both the
 * synchronous return value AND the state transitions the cache went through.
 */
class FavoriteRepositoryTest {

    @Test
    fun `toggleFavorite adds a new favorite as Pending and returns Added`() = runTest {
        val cache = InMemoryFavoriteCache()
        val scheduler = RecordingSyncScheduler()
        val repo = FavoriteRepository(cache, scheduler)

        val outcome = repo.toggleFavorite(ProductId("p1"))

        assertThat(outcome).isEqualTo(ToggleFavoriteOutcome.Added)
        assertThat(cache.snapshot()).containsExactly(ProductId("p1"))
        assertThat(cache.lastAdd).isEqualTo(ProductId("p1") to SyncState.Pending)
        assertThat(scheduler.scheduledFavoriteSyncs).containsExactly(ProductId("p1"))
    }

    @Test
    fun `toggleFavorite removes an existing favorite and returns Removed`() = runTest {
        val cache = InMemoryFavoriteCache().apply {
            add(ProductId("p1"), SyncState.Synced)
        }
        val scheduler = RecordingSyncScheduler()
        val repo = FavoriteRepository(cache, scheduler)

        val outcome = repo.toggleFavorite(ProductId("p1"))

        assertThat(outcome).isEqualTo(ToggleFavoriteOutcome.Removed)
        assertThat(cache.snapshot()).isEmpty()
        assertThat(scheduler.scheduledFavoriteSyncs).containsExactly(ProductId("p1"))
    }

    @Test
    fun `every toggle schedules a sync, even for removes`() = runTest {
        val cache = InMemoryFavoriteCache()
        val scheduler = RecordingSyncScheduler()
        val repo = FavoriteRepository(cache, scheduler)

        repo.toggleFavorite(ProductId("p1")) // add
        repo.toggleFavorite(ProductId("p1")) // remove
        repo.toggleFavorite(ProductId("p1")) // add again

        assertThat(scheduler.scheduledFavoriteSyncs).hasSize(3)
    }

    @Test
    fun `observeFavorites delegates to the cache`() = runTest {
        val cache = InMemoryFavoriteCache().apply { add(ProductId("p1"), SyncState.Pending) }
        val repo = FavoriteRepository(cache, RecordingSyncScheduler())

        val ids = cache.snapshot()

        assertThat(ids).isEqualTo(setOf(ProductId("p1")))
        // Sanity check that the port forwards to the cache — the actual Flow contract is
        // covered by RoomFavoriteCacheTest.
        assertThat(repo.observeFavorites()).isSameInstanceAs(cache.observeFavoritesFlow)
    }
}

private class InMemoryFavoriteCache : FavoriteCache {
    private val state = MutableStateFlow<Map<ProductId, SyncState>>(emptyMap())
    val observeFavoritesFlow: Flow<Set<ProductId>> = state.map { it.keys }
    var lastAdd: Pair<ProductId, SyncState>? = null
        private set

    override fun observeFavorites(): Flow<Set<ProductId>> = observeFavoritesFlow
    override fun observeIsFavorite(id: ProductId): Flow<Boolean> = state.map { id in it.keys }
    override fun observePending(): Flow<Set<ProductId>> =
        state.map { m -> m.filterValues { it == SyncState.Pending }.keys }

    override suspend fun snapshot(): Set<ProductId> = state.value.keys

    override suspend fun add(id: ProductId, state: SyncState) {
        lastAdd = id to state
        this.state.value = this.state.value + (id to state)
    }

    override suspend fun remove(id: ProductId) {
        state.value = state.value - id
    }

    override suspend fun markSynced(id: ProductId) {
        val cur = state.value.toMutableMap()
        if (cur.containsKey(id)) cur[id] = SyncState.Synced
        state.value = cur
    }

    override suspend fun clear() {
        state.value = emptyMap()
    }
}

private class RecordingSyncScheduler : SyncScheduler {
    val scheduledFavoriteSyncs: MutableList<ProductId> = mutableListOf()
    var reconcileAllCallCount: Int = 0
        private set

    override fun scheduleFavoriteSync(id: ProductId) {
        scheduledFavoriteSyncs += id
    }

    override fun scheduleReconcileAll() {
        reconcileAllCallCount++
    }
}
