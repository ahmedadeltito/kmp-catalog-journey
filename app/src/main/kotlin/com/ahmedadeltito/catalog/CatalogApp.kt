package com.ahmedadeltito.catalog

import android.app.Application
import com.ahmedadeltito.catalog.kernel.KernelContainer

/**
 * Application entry point. The one job of this class is to build the DI container once and
 * hand it out to whoever needs it.
 *
 * Week 3A note: the container itself moved into `:kernel`. The `:app` module is now what a
 * modular Android app should be — a thin shell over the actual architecture. When Week 3B
 * introduces Dagger, `KernelContainer` becomes `DaggerAppComponent` and nothing else changes.
 */
class CatalogApp : Application() {

    lateinit var container: KernelContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = KernelContainer(
            baseUrl = BuildConfig.RESTDB_BASE_URL,
            apiKey = BuildConfig.RESTDB_API_KEY,
            enableLogging = BuildConfig.DEBUG
        )
    }
}
