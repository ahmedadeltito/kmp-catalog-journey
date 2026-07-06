package com.ahmedadeltito.catalog.ui.search.di

import androidx.lifecycle.ViewModel
import com.ahmedadeltito.catalog.di.core.ViewModelKey
import com.ahmedadeltito.catalog.ui.search.SearchViewModel
import dagger.Binds
import dagger.Module
import dagger.multibindings.IntoMap

/**
 * Search feature's DI contribution. Same shape as `ListFeatureModule` — one binding into the
 * shared ViewModel map. The plugin pattern in its purest form: this module is the ONLY thing
 * that has to change when the search VM's dependencies grow.
 */
@Module
interface SearchFeatureModule {

    @Binds
    @IntoMap
    @ViewModelKey(SearchViewModel::class)
    fun bindSearchViewModel(vm: SearchViewModel): ViewModel
}
