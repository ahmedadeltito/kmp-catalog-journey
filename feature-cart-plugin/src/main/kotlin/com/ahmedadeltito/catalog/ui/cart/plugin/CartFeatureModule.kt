package com.ahmedadeltito.catalog.ui.cart.plugin

import androidx.lifecycle.ViewModel
import com.ahmedadeltito.catalog.deeplinks.api.DeepLinkHandler
import com.ahmedadeltito.catalog.deeplinks.plugin.DeepLinkPathKey
import com.ahmedadeltito.catalog.di.core.ViewModelKey
import com.ahmedadeltito.catalog.shared.ProductLookupPort
import com.ahmedadeltito.catalog.storage.api.CartCache
import com.ahmedadeltito.catalog.ui.cart.CartRepositoryPort
import com.ahmedadeltito.catalog.ui.cart.CartViewModel
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.multibindings.IntoMap
import javax.inject.Singleton

/**
 * The Cart plugin's contribution to the DI graph. Three things happen here:
 *
 *   1. `@Binds` `CartViewModel` into the shared `@IntoMap` `Map<Class<VM>, Provider<VM>>`
 *      so `AppViewModelFactory` can hand it out. Same shape as every other feature plugin.
 *   2. `@Provides` a `CartRepositoryPort` — the cross-feature adapter [CartRepository] that
 *      wraps `CartCache` (storage) and `ProductLookupPort` (catalog's cross-feature adapter).
 *   3. `@Provides @IntoMap @DeepLinkPathKey("cart")` a [CartDeepLinkHandler] so the deep-link
 *      dispatcher picks up "catalog://cart" routes without any central registry touch.
 */
@Module
abstract class CartFeatureModule {

    @Binds
    @IntoMap
    @ViewModelKey(CartViewModel::class)
    abstract fun bindCartViewModel(vm: CartViewModel): ViewModel

    companion object {

        @Provides
        @Singleton
        fun provideCartRepository(
            cache: CartCache,
            productLookup: ProductLookupPort
        ): CartRepositoryPort = CartRepository(cache = cache, productLookup = productLookup)

        @Provides
        @IntoMap
        @DeepLinkPathKey("cart")
        fun provideCartDeepLinkHandler(handler: CartDeepLinkHandler): DeepLinkHandler = handler
    }
}
