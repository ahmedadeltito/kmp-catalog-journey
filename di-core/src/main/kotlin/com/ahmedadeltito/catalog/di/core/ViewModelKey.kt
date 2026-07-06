package com.ahmedadeltito.catalog.di.core

import androidx.lifecycle.ViewModel
import dagger.MapKey
import kotlin.reflect.KClass

/**
 * The `@MapKey` that lets each feature module contribute its ViewModel into a shared
 * `Map<Class<out ViewModel>, Provider<ViewModel>>`. This is what makes the plugin pattern
 * work — [AppViewModelFactory] iterates the map without knowing which VMs exist.
 *
 * Usage in a feature module:
 * ```
 * @Module
 * interface ListFeatureModule {
 *     @Binds @IntoMap @ViewModelKey(ProductListViewModel::class)
 *     fun bind(vm: ProductListViewModel): ViewModel
 * }
 * ```
 *
 * Adding a new feature = adding a new module with one @Binds. The kernel doesn't change.
 */
@MapKey
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class ViewModelKey(val value: KClass<out ViewModel>)
