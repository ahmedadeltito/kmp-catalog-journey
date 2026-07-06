package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.storage.api.FavoriteCache

/**
 * Runs the [FavoriteCacheContract] against [InMemoryFavoriteCache]. Twin of
 * [InMemoryProductCacheContractTest].
 */
class InMemoryFavoriteCacheContractTest : FavoriteCacheContract() {
    override fun createCache(): FavoriteCache = InMemoryFavoriteCache()
}
