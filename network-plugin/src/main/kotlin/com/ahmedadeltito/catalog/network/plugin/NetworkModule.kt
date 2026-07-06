package com.ahmedadeltito.catalog.network.plugin

import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.network.api.NetworkComponent
import com.ahmedadeltito.catalog.network.api.ServiceFactory
import com.ahmedadeltito.catalog.network.impl.RetrofitServiceFactory
import dagger.Module
import dagger.Provides
import javax.inject.Singleton

/**
 * The Dagger `@Module` for the network plugin. Moved here from `:network-impl` in the Week 5
 * refactor so that `:network-impl` becomes a pure adapter module (no Dagger annotations).
 *
 * ### What changed vs. the Week 4 version
 *
 *   * Before: `@Binds` bound `RetrofitServiceFactory` (with `@Inject constructor`) to
 *             `ServiceFactory`. Dagger drove the construction.
 *   * After: `@Provides` builds `RetrofitServiceFactory` manually. Dagger doesn't touch the
 *             constructor. That's what lets `:network-impl` drop its Dagger dependency.
 *
 * The `[NetworkComponent]` @Provides is what makes the plugin composable — downstream code
 * asks for a `NetworkComponent` (a stable, small interface) rather than a `ServiceFactory`
 * directly. If we later add DNS caching or an auth-session accessor, it goes on the component.
 *
 * `@Singleton` here means "one instance per AppComponent". OkHttp keeps a connection pool
 * internally; sharing one client across the app is the standard Retrofit setup.
 */
@Module
object NetworkModule {

    @Provides
    @Singleton
    fun provideServiceFactory(config: HttpClientConfig): ServiceFactory =
        RetrofitServiceFactory(config = config)

    @Provides
    @Singleton
    fun provideNetworkComponent(serviceFactory: ServiceFactory): NetworkComponent =
        object : NetworkComponent {
            override val serviceFactory: ServiceFactory = serviceFactory
        }
}
