package com.ahmedadeltito.catalog.domain.port

import com.ahmedadeltito.catalog.domain.model.ProductId

/**
 * Domain port for the *network side* of favorites: pushing local favorite mutations to
 * whatever backend owns the user's favorites list.
 *
 * ### Why this is separate from [FavoriteRepositoryPort]
 *
 * `FavoriteRepositoryPort` speaks to the app: "toggle this favorite locally, and eventually
 * make it stick server-side". This port speaks to the network layer: "make it stick right
 * now — you have a network connection, do the round trip".
 *
 * The [SyncScheduler] wakes up a WorkManager job (or equivalent) which calls this port to
 * do the actual PUT/DELETE. Separating them keeps the repository free of retry / backoff /
 * connectivity concerns, and keeps the worker free of cache-management concerns.
 *
 * ### Failure semantics
 *
 * Implementations should throw `DomainError` on failure — the worker maps that to the
 * appropriate WorkManager outcome (`Result.retry()` for transient errors, `Result.failure()`
 * for terminal ones), and the rollback happens at the worker layer.
 */
interface FavoriteSyncGateway {

    /**
     * Tell the backend the user has favorited [id]. Idempotent — safe to retry.
     */
    suspend fun pushAdded(id: ProductId)

    /**
     * Tell the backend the user has un-favorited [id]. Idempotent — safe to retry.
     */
    suspend fun pushRemoved(id: ProductId)
}
