package com.ahmedadeltito.catalog.ui.favorites.di

import androidx.lifecycle.ViewModel
import com.ahmedadeltito.catalog.di.core.ViewModelKey
import com.ahmedadeltito.catalog.ui.favorites.FavoritesViewModel
import dagger.Binds
import dagger.Module
import dagger.multibindings.IntoMap

/**
 * Contributes [FavoritesViewModel] to the shared `AppViewModelFactory` multibinding map.
 *
 * The Week 3B convention repeats here: DI wiring for a feature lives inside the feature
 * module itself. Week 5's `-plugin` refactor will pull these `-di` packages out into
 * sibling `-plugin` modules so features can be enabled/disabled purely by changing the
 * kernel's dependency list.
 */
@Module
interface FavoritesFeatureModule {

    @Binds
    @IntoMap
    @ViewModelKey(FavoritesViewModel::class)
    fun bindFavoritesViewModel(vm: FavoritesViewModel): ViewModel
}
