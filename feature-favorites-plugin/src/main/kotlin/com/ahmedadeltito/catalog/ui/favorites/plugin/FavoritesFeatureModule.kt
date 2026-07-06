package com.ahmedadeltito.catalog.ui.favorites.plugin

import androidx.lifecycle.ViewModel
import com.ahmedadeltito.catalog.di.core.ViewModelKey
import com.ahmedadeltito.catalog.ui.favorites.FavoritesViewModel
import dagger.Binds
import dagger.Module
import dagger.multibindings.IntoMap

/**
 * Contributes [FavoritesViewModel] to the shared `AppViewModelFactory` multibinding map.
 *
 * Moved from `:feature-favorites/di/` to `:feature-favorites-plugin/` in the Week 5 refactor —
 * the feature module now holds only UI + VM + state, while this plugin module handles wiring.
 */
@Module
interface FavoritesFeatureModule {

    @Binds
    @IntoMap
    @ViewModelKey(FavoritesViewModel::class)
    fun bindFavoritesViewModel(vm: FavoritesViewModel): ViewModel
}
