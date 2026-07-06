package com.ahmedadeltito.catalog.storage.api

import com.ahmedadeltito.catalog.domain.model.ProductId
import kotlinx.coroutines.flow.Flow

/**
 * The reactive favorites cache.
 *
 * The cache stores **local intent**: which products the user has favorited on this device.
 * Whether the server knows about those favorites yet is tracked separately via [SyncState].
 * That separation is what makes the optimistic-write-with-rollback pattern possible.
 *
 * ### Sync state semantics
 *
 * When a user taps the heart:
 *   1. `set(id, favorited = true, state = SyncState.Pending)` — the UI heart lights up
 *      immediately because `observeFavorites()` re-emits.
 *   2. `SyncFavoriteWorker` runs — POSTs to the server.
 *   3. On success → `markSynced(id)` (state becomes `Synced`).
 *   4. On terminal failure → `remove(id)` (rollback — the heart goes back to grey).
 *
 * The server is authoritative for what "favorited" means _globally_; the cache is
 * authoritative for what the user sees _locally_. When they disagree, the cache wins for
 * display, but a Pending state means "we're still trying to reconcile".
 */
interface FavoriteCache {

    /**
     * Emits the current set of favorited product IDs, then re-emits on every mutation.
     * Includes both `Pending` and `Synced` entries — from the UI's perspective, both mean
     * "user has favorited this product".
     */
    fun observeFavorites(): Flow<Set<ProductId>>

    /**
     * Emits `true` if [id] is in the favorites set, `false` otherwise. Convenience for the
     * detail screen — same underlying stream as [observeFavorites], scoped to one product.
     */
    fun observeIsFavorite(id: ProductId): Flow<Boolean>

    /**
     * Emits the set of favorites that have `SyncState.Pending` — used by the sync worker
     * on startup to reconcile any writes that were queued while the app was offline.
     */
    fun observePending(): Flow<Set<ProductId>>

    /**
     * Snapshot read. Prefer the observers above for anything UI-facing.
     */
    suspend fun snapshot(): Set<ProductId>

    /**
     * Add [id] to the favorites cache with the given [state]. Overwrites any existing entry
     * for the same id. Used by:
     *   * The repository on user tap → `Pending`
     *   * The sync worker on success → `Synced`
     */
    suspend fun add(id: ProductId, state: SyncState)

    /**
     * Remove [id] from the favorites cache. Used by:
     *   * The repository on user un-tap
     *   * The sync worker on terminal server-side rejection (rollback of an optimistic write)
     */
    suspend fun remove(id: ProductId)

    /**
     * Transition an existing favorite from [SyncState.Pending] to [SyncState.Synced].
     * No-op if the id isn't in the cache (worker running against a rolled-back write).
     */
    suspend fun markSynced(id: ProductId)

    /**
     * Clear all cached favorites. Not used in production; exists for tests and future sign-out.
     */
    suspend fun clear()
}

/**
 * Where a cached favorite stands in the reconciliation dance with the server.
 *
 * `Pending` — the user tapped, the local write happened, but the server hasn't confirmed.
 *             The UI shows the favorite; the sync worker will try to push it.
 * `Synced`  — the server has acknowledged the favorite. Nothing to do.
 */
enum class SyncState { Pending, Synced }
