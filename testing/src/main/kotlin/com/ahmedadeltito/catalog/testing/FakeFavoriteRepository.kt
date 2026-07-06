package com.ahmedadeltito.catalog.testing

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.ToggleFavoriteOutcome
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/**
 * Hand-rolled fake for `FavoriteRepositoryPort`. Simulates the local-write half of the
 * optimistic-write-with-rollback pattern; no sync layer, no work scheduling.
 *
 *   val favorites = FakeFavoriteRepository().withFavorites(SampleProducts.Keyboard.id)
 *
 * `toggleFavorite` records call counts so tests can assert on tap-then-untap sequences.
 */
class FakeFavoriteRepository : FavoriteRepositoryPort {

    private val favorites = MutableStateFlow<Set<ProductId>>(emptySet())

    var toggleCallCount: Int = 0
        private set

    fun withFavorites(ids: Set<ProductId>): FakeFavoriteRepository = apply {
        favorites.value = ids
    }

    fun withFavorites(vararg rawIds: String): FakeFavoriteRepository = apply {
        favorites.value = rawIds.map { ProductId(it) }.toSet()
    }

    override fun observeFavorites(): Flow<Set<ProductId>> = favorites

    override fun observeIsFavorite(id: ProductId): Flow<Boolean> =
        favorites.map { id in it }

    override suspend fun toggleFavorite(id: ProductId): ToggleFavoriteOutcome {
        toggleCallCount++
        val currentlyFavorited = id in favorites.value
        favorites.update { current ->
            if (currentlyFavorited) current - id else current + id
        }
        return if (currentlyFavorited) ToggleFavoriteOutcome.Removed else ToggleFavoriteOutcome.Added
    }
}
