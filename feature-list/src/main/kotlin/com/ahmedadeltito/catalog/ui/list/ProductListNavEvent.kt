package com.ahmedadeltito.catalog.ui.list

import com.ahmedadeltito.catalog.domain.model.ProductId

/**
 * One-shot events the ViewModel emits back to the screen — things that should happen exactly once,
 * not survive rotation, and not be part of `UiState`. Navigation is the classic example.
 *
 * We expose these through `Channel(BUFFERED)` in the ViewModel and collect as `Flow` in the
 * composable via `LaunchedEffect(Unit)`. See `ProductListScreen`.
 */
sealed interface ProductListNavEvent {
    data class NavigateToDetail(val id: ProductId) : ProductListNavEvent
}
