package com.ahmedadeltito.catalog.kernel

import com.ahmedadeltito.catalog.data.decorator.LogSink
import dagger.Module
import dagger.Provides
import javax.inject.Singleton

/**
 * Binds the [LogSink] contract (declared in :catalog-impl) to the Android-backed
 * implementation that lives here in :kernel. This is the one place the app is allowed to
 * bridge `android.util.Log` into the domain-facing seam.
 *
 * Splitting the abstraction (in :catalog-impl) from its Android backing (here) is what lets
 * :catalog-impl stay a pure Kotlin module — Week 6's KMP migration can move most of
 * :catalog-impl into `commonMain` without carrying Android with it.
 */
@Module
object LoggingModule {

    @Provides
    @Singleton
    fun provideLogSink(): LogSink = AndroidLogSink
}
