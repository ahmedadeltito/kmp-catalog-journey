package com.ahmedadeltito.catalog.ui.search.plugin

import androidx.lifecycle.ViewModel
import com.ahmedadeltito.catalog.di.core.ViewModelKey
import com.ahmedadeltito.catalog.ui.search.SearchViewModel
import dagger.Binds
import dagger.Module
import dagger.multibindings.IntoMap

/**
 * Search feature's DI contribution. Same shape as [ListFeatureModule][com.ahmedadeltito.catalog.ui.list.plugin.ListFeatureModule]:
 * one `@Binds` funnelling the VM into the shared multibinding map.
 *
 * Moved from `:feature-search/di/` to `:feature-search-plugin/` in the Week 5 refactor.
 */
@Module
interface SearchFeatureModule {

    @Binds
    @IntoMap
    @ViewModelKey(SearchViewModel::class)
    fun bindSearchViewModel(vm: SearchViewModel): ViewModel
}
