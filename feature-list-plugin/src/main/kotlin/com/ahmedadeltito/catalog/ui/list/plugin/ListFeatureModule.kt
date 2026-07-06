package com.ahmedadeltito.catalog.ui.list.plugin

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
 * ### Week 5: this module moved out of `:feature-list`
 *
 * Before Week 5, `ListFeatureModule` lived inside `:feature-list` alongside its VM. The
 * refactor pulls it into `:feature-list-plugin` so the pattern matches the taxonomy from
 * `Hexagonal & Plugin Architecture in Mobile.md`: the feature module holds only UI + VM +
 * state; the plugin module holds the wiring.
 *
 * The `@IntoMap` + `@ViewModelKey` combo funnels this into the shared
 * `Map<Class<out ViewModel>, Provider<ViewModel>>` that `AppViewModelFactory` reads. Adding
 * a new VM to the list feature is a two-line change here — the kernel never learns the
 * VM's name.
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
