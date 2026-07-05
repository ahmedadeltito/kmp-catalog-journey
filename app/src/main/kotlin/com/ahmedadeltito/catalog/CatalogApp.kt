package com.ahmedadeltito.catalog

import android.app.Application

/**
 * Application entry point. The one job of this class is to build the DI container once and hand
 * it out to whoever needs it. When Week 3B introduces Dagger, this class swaps `AppContainer`
 * for a `DaggerAppComponent` — nothing else in the codebase has to change.
 */
class CatalogApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(
            baseUrl = BuildConfig.RESTDB_BASE_URL,
            apiKey = BuildConfig.RESTDB_API_KEY,
            enableLogging = BuildConfig.DEBUG
        )
    }
}
