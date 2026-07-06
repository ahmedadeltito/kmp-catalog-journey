package com.ahmedadeltito.catalog.data

import com.ahmedadeltito.catalog.data.remote.RestdbFavoriteApiService
import com.ahmedadeltito.catalog.data.remote.dto.FavoriteDto
import com.ahmedadeltito.catalog.data.remote.toDomainError
import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.FavoriteSyncGateway
import com.ahmedadeltito.catalog.network.api.ServiceFactory
import com.ahmedadeltito.catalog.network.api.create
import javax.inject.Inject

/**
 * The concrete network-side sync for favorites — the piece the background worker calls to
 * actually push a mutation to restdb.
 *
 * Separated from [FavoriteRepository][com.ahmedadeltito.catalog.data.FavoriteRepository] on
 * purpose: the repository speaks to the app ("here's the local truth"), this gateway speaks
 * to the network ("push this truth to the server, now"). The worker owns the sequencing,
 * backoff, and rollback — see `SyncFavoriteWorker` in :kernel.
 */
class FavoriteSyncGatewayImpl @Inject constructor(
    serviceFactory: ServiceFactory
) : FavoriteSyncGateway {

    private val api: RestdbFavoriteApiService = serviceFactory.create()

    override suspend fun pushAdded(id: ProductId) {
        try {
            api.addFavorite(FavoriteDto(productId = id.value))
        } catch (t: Throwable) {
            throw t.toDomainError()
        }
    }

    override suspend fun pushRemoved(id: ProductId) {
        try {
            api.removeFavorite(id.value)
        } catch (t: Throwable) {
            throw t.toDomainError()
        }
    }
}
