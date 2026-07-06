package com.ahmedadeltito.catalog.di.core

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import javax.inject.Inject
import javax.inject.Provider

/**
 * The one `ViewModelProvider.Factory` the whole app uses. Dagger injects a map of
 * `Class<out ViewModel>` → `Provider<ViewModel>` where every entry was contributed by some
 * feature module's `@Binds @IntoMap @ViewModelKey(...)`.
 *
 * At construction time (Compose's `viewModel(factory = ...)` calls into here), the factory
 * looks up the requested VM class and invokes its provider. Dagger has already wired every
 * dependency — no manual `new SomeViewModel(...)` anywhere in the app.
 *
 * Note: `@JvmSuppressWildcards` on the Provider is Dagger's dance for Kotlin's variance —
 * without it, Dagger sees `Provider<? extends ViewModel>` and can't populate the map.
 *
 * ProductDetailViewModel is deliberately NOT in this map — it needs a runtime `productId`
 * argument and is provided via [dagger.assisted.AssistedInject] instead. See the detail
 * feature module for that wiring.
 */
class AppViewModelFactory @Inject constructor(
    private val providers: Map<Class<out ViewModel>, @JvmSuppressWildcards Provider<ViewModel>>
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        val provider = providers[modelClass]
            ?: throw IllegalStateException(
                "No Dagger binding for ViewModel ${modelClass.simpleName}. " +
                    "Add @Binds @IntoMap @ViewModelKey(${modelClass.simpleName}::class) " +
                    "in the feature module."
            )
        @Suppress("UNCHECKED_CAST")
        return provider.get() as T
    }
}
