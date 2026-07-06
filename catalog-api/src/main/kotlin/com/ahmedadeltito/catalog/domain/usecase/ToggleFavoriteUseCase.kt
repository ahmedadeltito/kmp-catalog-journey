package com.ahmedadeltito.catalog.domain.usecase

import com.ahmedadeltito.catalog.domain.model.ProductId
import com.ahmedadeltito.catalog.domain.port.FavoriteRepositoryPort
import com.ahmedadeltito.catalog.domain.port.ToggleFavoriteOutcome

/**
 * Toggle the favorite state of one product.
 *
 * Returns the [ToggleFavoriteOutcome] so screens can show the appropriate confirmation
 * (e.g., a snackbar with "Added to favorites" vs. "Removed"). Whether the eventual
 * background sync succeeds is fire-and-forget from the caller's perspective — a terminal
 * server-side failure will emit through the app-wide error bus and roll the cache back on
 * its own timeline.
 */
class ToggleFavoriteUseCase(
    private val repository: FavoriteRepositoryPort
) {
    suspend operator fun invoke(id: ProductId): ToggleFavoriteOutcome =
        repository.toggleFavorite(id)
}
