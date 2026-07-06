package com.ahmedadeltito.catalog

import android.app.Application
import androidx.work.Configuration
import com.ahmedadeltito.catalog.kernel.AppComponent
import com.ahmedadeltito.catalog.kernel.DaggerAppComponent
import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.toggles.api.CatalogToggles
import com.ahmedadeltito.catalog.toggles.impl.ToggleOverrides

/**
 * Application entry point. Builds the Dagger [AppComponent] once, at process start, and hands
 * it to whoever needs it (currently `MainActivity` for the UI graph, WorkManager for the
 * background worker factory).
 *
 * ### Week 4 additions
 *
 *  * Implements [Configuration.Provider] — WorkManager reads this at first `getInstance()`
 *    and installs the Dagger-backed `CatalogWorkerFactory`. Without this, the workers we
 *    register with `@AssistedInject` couldn't be constructed (WorkManager's default factory
 *    only handles zero-dep workers).
 *  * Passes `applicationContext` into the component via `@BindsInstance` — Room needs it to
 *    open the SQLite file, WorkManager needs it to enqueue jobs.
 *  * Fires `syncScheduler.scheduleReconcileAll()` on cold start — flushes any favorites that
 *    were toggled locally in a previous session but never made it to the server (e.g., the
 *    user toggled while offline and then killed the app).
 */
class CatalogApp : Application(), Configuration.Provider {

    lateinit var component: AppComponent
        private set

    override fun onCreate() {
        super.onCreate()
        component = DaggerAppComponent.factory().create(
            context = applicationContext,
            config = HttpClientConfig(
                baseUrl = BuildConfig.RESTDB_BASE_URL,
                apiKey = BuildConfig.RESTDB_API_KEY,
                enableLogging = BuildConfig.DEBUG
            ),
            overrides = readToggleOverrides()
        )

        // Kick a reconcile pass so any favorites-toggled-while-offline from a previous
        // session get pushed to the server now that we're up. WorkManager's network
        // constraint parks the job if we're still offline; it fires as soon as we're not.
        component.syncScheduler().scheduleReconcileAll()
    }

    /**
     * WorkManager reads this exactly once per process to pick up the custom worker factory
     * that knows how to instantiate our Dagger-injected workers.
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(component.workerFactory())
            .build()

    /**
     * The one place we translate build-time config into a `ToggleOverrides`. Kept tiny and
     * loud — every toggle that reads from BuildConfig is listed here explicitly. If a toggle
     * isn't listed, [InMemoryToggles][com.ahmedadeltito.catalog.toggles.impl.InMemoryToggles]
     * falls back to [Toggle.defaultValue][com.ahmedadeltito.catalog.toggles.api.Toggle.defaultValue].
     */
    private fun readToggleOverrides(): ToggleOverrides = ToggleOverrides(
        mapOf(
            CatalogToggles.NetworkRetryEnabled.key to BuildConfig.TOGGLE_NETWORK_RETRY_ENABLED
        )
    )
}
