package com.ahmedadeltito.catalog.toggles.plugin

import com.ahmedadeltito.catalog.toggles.api.Toggles
import com.ahmedadeltito.catalog.toggles.api.TogglesComponent
import com.ahmedadeltito.catalog.toggles.impl.InMemoryToggles
import com.ahmedadeltito.catalog.toggles.impl.ToggleOverrides
import dagger.Module
import dagger.Provides
import javax.inject.Singleton

/**
 * The Dagger `@Module` that binds [Toggles] to [InMemoryToggles] and exposes them via
 * [TogglesComponent]. Moved out of `:toggles-impl` in the Week 5 refactor.
 *
 * `[ToggleOverrides]` is injected — it comes into the graph via `@BindsInstance` on
 * `AppComponent.Factory`. That's why the plugin doesn't need to know where the overrides
 * originate (BuildConfig, remote config, tests) — Dagger routes them for us.
 */
@Module
object TogglesModule {

    @Provides
    @Singleton
    fun provideToggles(overrides: ToggleOverrides): Toggles = InMemoryToggles(overrides.values)

    @Provides
    @Singleton
    fun provideTogglesComponent(toggles: Toggles): TogglesComponent =
        object : TogglesComponent {
            override val toggles: Toggles = toggles
        }
}
