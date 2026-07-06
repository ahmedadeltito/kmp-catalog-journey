package com.ahmedadeltito.catalog.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ahmedadeltito.catalog.domain.usecase.ObserveFavoriteProductsUseCase
import com.ahmedadeltito.catalog.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for the Favorites screen.
 *
 * ### Simpler than List / Detail
 *
 * There's no `refresh` intent because there's nothing to refresh — favorites are local-first,
 * and the underlying product cache is refreshed by the List / Detail screens. The Favorites
 * screen just observes the intersection of the two caches. `combine(...)` in the use case
 * does the join.
 *
 * ### The Loading → Empty / Loaded transition
 *
 * On first mount the underlying stream hasn't emitted yet — `Loading`. As soon as it emits
 * for the first time we transition to `Loaded` (or `Empty` if the intersection is empty).
 * There's no true "error" state — the cache reads don't fail — but we keep the sealed
 * `Error` case for symmetry and for future extensions (e.g., a sign-out flow that clears
 * the cache and then reports the anonymous state).
 */
class FavoritesViewModel @Inject constructor(
    observeFavoriteProducts: ObserveFavoriteProductsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase
) : ViewModel() {

    val state: StateFlow<FavoritesUiState> =
        observeFavoriteProducts()
            .map<_, FavoritesUiState> { items ->
                if (items.isEmpty()) FavoritesUiState.Empty
                else FavoritesUiState.Loaded(items = items)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = FavoritesUiState.Loading
            )

    private val _navEvents = Channel<FavoritesNavEvent>(
        capacity = Channel.BUFFERED,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val navEvents = _navEvents.receiveAsFlow()

    fun onIntent(intent: FavoritesUiIntent) {
        when (intent) {
            is FavoritesUiIntent.OpenProduct ->
                _navEvents.trySend(FavoritesNavEvent.NavigateToDetail(intent.id))

            is FavoritesUiIntent.ToggleFavorite -> viewModelScope.launch {
                // Fire-and-forget: the local write happens immediately, the flow re-emits,
                // and the row disappears from this screen automatically. Background sync is
                // the SyncScheduler / WorkManager's problem.
                toggleFavorite(intent.id)
            }

            FavoritesUiIntent.Retry -> {
                // No-op for now — there's no failure surface. Kept for future policies.
            }
        }
    }
}
