package com.ahmedadeltito.catalog.ui.list.di

import androidx.lifecycle.ViewModel
import com.ahmedadeltito.catalog.di.core.ViewModelKey
import com.ahmedadeltito.catalog.ui.list.ProductListViewModel
import dagger.Binds
import dagger.Module
import dagger.multibindings.IntoMap

/**
 * The list feature's contribution to the DI graph — one binding, one line of intent:
 *
 *     "When someone asks for a ViewModel with key ProductListViewModel::class, hand them one."
 *
 * The @IntoMap + @ViewModelKey combo funnels this into the shared
 * `Map<Class<out ViewModel>, Provider<ViewModel>>` that AppViewModelFactory reads. Adding a
 * new feature = adding a new @Module with a mirror @Binds line and including it in
 * AppComponent. The kernel itself never learns the ViewModel's name.
 *
 * `@Binds` (not `@Provides`) because the body is a pure "the abstract type IS the concrete
 * type" mapping — Dagger generates zero constructor calls, just a cast.
 */
@Module
interface ListFeatureModule {

    @Binds
    @IntoMap
    @ViewModelKey(ProductListViewModel::class)
    fun bindProductListViewModel(vm: ProductListViewModel): ViewModel
}
