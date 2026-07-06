package com.ahmedadeltito.catalog.network.impl

import com.ahmedadeltito.catalog.network.api.ServiceFactory
import dagger.Binds
import dagger.Module
import javax.inject.Singleton

/**
 * Binds the [ServiceFactory] contract to Retrofit's implementation. That's it — one @Binds.
 *
 * Notice what's NOT in this module: an `HttpClientConfig` provider. The config is built by
 * :app from BuildConfig values and passed into `AppComponent.Builder` via `@BindsInstance`.
 * Keeping it out of the module means:
 *   * Tests can stub the config trivially — no Robolectric, no BuildConfig at all.
 *   * Week 6's KMP swap can drop in a `KtorServiceFactory` in a new module without
 *     replicating the config machinery.
 *
 * `@Binds` is preferred over `@Provides` when the body would be a one-liner constructor call —
 * @Binds generates less code and the intent ("this interface is that class") reads clearer.
 */
@Module
interface NetworkModule {

    @Binds
    @Singleton
    fun bindServiceFactory(factory: RetrofitServiceFactory): ServiceFactory
}
