package com.ahmedadeltito.catalog

import android.app.Application
import com.ahmedadeltito.catalog.kernel.AppComponent
import com.ahmedadeltito.catalog.kernel.DaggerAppComponent
import com.ahmedadeltito.catalog.network.api.HttpClientConfig
import com.ahmedadeltito.catalog.toggles.api.CatalogToggles
import com.ahmedadeltito.catalog.toggles.impl.ToggleOverrides

/**
 * Application entry point. Builds the Dagger [AppComponent] once, at process start, and hands
 * it to whoever needs it (currently just `MainActivity`).
 *
 * Compare to Week 3A: this class used to hold a hand-rolled `KernelContainer` full of `lazy`
 * fields wiring dependencies together. That's gone — Dagger generates the equivalent code at
 * build time. The `create(...)` call below is the only remaining hand-typed instantiation in
 * the whole composition path.
 *
 * ### What flows in via `@BindsInstance`
 *
 *  * [HttpClientConfig] — restdb credentials + a debug-only logging flag, all read from
 *    `local.properties` and surfaced as `BuildConfig` constants at build time.
 *  * [ToggleOverrides] — for now, only reads the retry toggle from BuildConfig. A remote
 *    registry (Firebase Remote Config etc.) would populate this same map at boot in a later
 *    week — no code above :app would change.
 */
class CatalogApp : Application() {

    lateinit var component: AppComponent
        private set

    override fun onCreate() {
        super.onCreate()
        component = DaggerAppComponent.factory().create(
            config = HttpClientConfig(
                baseUrl = BuildConfig.RESTDB_BASE_URL,
                apiKey = BuildConfig.RESTDB_API_KEY,
                enableLogging = BuildConfig.DEBUG
            ),
            overrides = readToggleOverrides()
        )
    }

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
