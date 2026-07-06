package com.ahmedadeltito.catalog.testing

import app.cash.turbine.test
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.FavoriteCache
import com.ahmedadeltito.catalog.storage.api.SyncState
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test

/**
 * Contract test for any [FavoriteCache] implementation.
 *
 * The favorite cache is more subtle than the product cache: it tracks *local intent* — a
 * favorite might be `Pending` (user tapped, server hasn't ack'd) or `Synced`. The tests
 * pin the exact semantics of that state machine so every impl handles it the same way.
 *
 * Subclass and provide a fresh impl per test — see [ProductCacheContract] for the pattern.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class FavoriteCacheContract {

    protected abstract fun createCache(): FavoriteCache

    protected lateinit var cache: FavoriteCache
        private set

    @Before
    fun setUpContract() {
        cache = createCache()
    }

    // ---- snapshot / observeFavorites ---------------------------------------------------------

    @Test
    fun `snapshot is empty on a fresh cache`() = runTest {
        assertThat(cache.snapshot()).isEmpty()
    }

    @Test
    fun `add then snapshot returns the id`() = runTest {
        cache.add(ID_1, SyncState.Pending)

        assertThat(cache.snapshot()).containsExactly(ID_1)
    }

    @Test
    fun `observeFavorites emits added ids and re-emits on remove`() = runTest {
        cache.observeFavorites().test {
            assertThat(awaitItem()).isEmpty()

            cache.add(ID_1, SyncState.Synced)
            assertThat(awaitItem()).containsExactly(ID_1)

            cache.add(ID_2, SyncState.Pending)
            assertThat(awaitItem()).containsExactly(ID_1, ID_2)

            cache.remove(ID_1)
            assertThat(awaitItem()).containsExactly(ID_2)

            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- observeIsFavorite -------------------------------------------------------------------

    @Test
    fun `observeIsFavorite emits false then true then false as the entry churns`() = runTest {
        cache.observeIsFavorite(ID_1).test {
            assertThat(awaitItem()).isFalse()

            cache.add(ID_1, SyncState.Pending)
            assertThat(awaitItem()).isTrue()

            cache.remove(ID_1)
            assertThat(awaitItem()).isFalse()

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `observeIsFavorite is unaffected by writes to other ids`() = runTest {
        cache.observeIsFavorite(ID_1).test {
            assertThat(awaitItem()).isFalse()

            cache.add(ID_2, SyncState.Synced)
            // No emission for ID_1 — an unrelated add should not trigger a re-emit (distinctUntilChanged).
            expectNoEvents()

            cancelAndIgnoreRemainingEvents()
        }
    }

    // ---- observePending ----------------------------------------------------------------------

    @Test
    fun `observePending only surfaces entries in Pending state`() = runTest {
        cache.add(ID_1, SyncState.Pending)
        cache.add(ID_2, SyncState.Synced)

        // Snapshot the stream once both writes have settled — the interesting invariant
        // isn't the emission cadence (some impls dedupe when only Synced changes), it's
        // that the pending set contains exactly the Pending id.
        cache.observePending().test {
            assertThat(awaitItem()).containsExactly(ID_1)
            cancelAndIgnoreRemainingEvents()
        }

        // And the full favorites set contains both.
        assertThat(cache.snapshot()).containsExactly(ID_1, ID_2)
    }

    @Test
    fun `markSynced moves an entry out of the pending set`() = runTest {
        cache.add(ID_1, SyncState.Pending)

        cache.observePending().test {
            assertThat(awaitItem()).containsExactly(ID_1)

            cache.markSynced(ID_1)
            assertThat(awaitItem()).isEmpty()

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `markSynced is a no-op when the id is not cached`() = runTest {
        // Explicit no-op — worker safely calls this after a server ack even if the local
        // write was already rolled back.
        cache.markSynced(ID_1)

        assertThat(cache.snapshot()).isEmpty()
    }

    // ---- add semantics -----------------------------------------------------------------------

    @Test
    fun `add of the same id with a new state overwrites`() = runTest {
        cache.add(ID_1, SyncState.Pending)
        cache.add(ID_1, SyncState.Synced)

        cache.observePending().test {
            assertThat(awaitItem()).isEmpty()
            cancelAndIgnoreRemainingEvents()
        }
        assertThat(cache.snapshot()).containsExactly(ID_1)
    }

    // ---- remove / clear ----------------------------------------------------------------------

    @Test
    fun `remove of a non-existent id is a no-op`() = runTest {
        cache.remove(ID_1)

        assertThat(cache.snapshot()).isEmpty()
    }

    @Test
    fun `clear wipes everything`() = runTest {
        cache.add(ID_1, SyncState.Pending)
        cache.add(ID_2, SyncState.Synced)

        cache.clear()

        assertThat(cache.snapshot()).isEmpty()
    }

    companion object {
        private val ID_1 = ProductId("prod-1")
        private val ID_2 = ProductId("prod-2")
    }
}
