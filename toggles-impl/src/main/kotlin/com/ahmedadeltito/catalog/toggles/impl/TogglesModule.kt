package com.ahmedadeltito.catalog.toggles.impl

import com.ahmedadeltito.catalog.toggles.api.Toggles
import dagger.Module
import dagger.Provides
import javax.inject.Singleton

/**
 * The Dagger `@Module` that binds the [Toggles] contract to [InMemoryToggles]. Included by
 * `AppComponent` in :kernel.
 *
 * `@Singleton` here means "one instance per AppComponent" — for this branch, that's the whole
 * app lifetime, since there's only one component. Every `@Provides` in every module uses
 * `@Singleton` for consistency; introducing custom scopes (`@FeatureScope` on subcomponents,
 * for example) is a later-weeks concern once we have per-feature caches to justify one.
 */
@Module
object TogglesModule {

    @Provides
    @Singleton
    fun provideToggles(overrides: ToggleOverrides): Toggles = InMemoryToggles(overrides.values)
}
