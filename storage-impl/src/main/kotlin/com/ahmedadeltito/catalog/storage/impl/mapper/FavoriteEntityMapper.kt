package com.ahmedadeltito.catalog.storage.impl.mapper

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.storage.api.SyncState
import com.ahmedadeltito.catalog.storage.impl.db.FavoriteEntity

internal fun FavoriteEntity.toDomainId(): ProductId = ProductId(productId)

internal fun FavoriteEntity.toSyncState(): SyncState = when (syncState) {
    SyncState.Pending.name -> SyncState.Pending
    SyncState.Synced.name -> SyncState.Synced
    else -> SyncState.Pending
}

internal fun favoriteEntity(id: ProductId, state: SyncState, updatedAt: Long): FavoriteEntity =
    FavoriteEntity(
        productId = id.value,
        syncState = state.name,
        updatedAt = updatedAt
    )
