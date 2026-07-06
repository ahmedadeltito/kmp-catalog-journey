package com.ahmedadeltito.catalog.analytics.plugin

import com.ahmedadeltito.catalog.analytics.api.AnalyticsEvent
import com.ahmedadeltito.catalog.analytics.api.AnalyticsSink
import dagger.Module
import dagger.Provides
import dagger.multibindings.ElementsIntoSet
import javax.inject.Qualifier
import javax.inject.Singleton

/**
 * Dagger wiring for the analytics plugin.
 *
 * ### The multibinding pattern
 *
 * Any module in the graph can contribute an [AnalyticsSink] to the `@IntoSet` collection
 * via a `@Provides @IntoSet` method. Feature plugins (Cart, List, Detail, etc.) can register
 * their own vendor-specific sinks — or a debug logger, or a test-capturing sink.
 *
 * This module bootstraps an empty set (so Dagger doesn't fail when no one contributes) and
 * exposes a fan-out sink that iterates every registered contribution.
 *
 * ### Why a fan-out sink instead of just a `Set<AnalyticsSink>`
 *
 * Consumers want to write `analytics.log(event)`, not `sinks.forEach { it.log(event) }`.
 * Wrapping the multibinding set in a `FanOutAnalyticsSink` makes the call site symmetric
 * with any single sink, and lets us add cross-cutting concerns later (rate limiting,
 * PII scrubbing, sampling) in one place.
 *
 * ### Sample debug sink
 *
 * `:app` ships a debug-only [DebugLogSink] via `@IntoSet` so every event in dev builds
 * ends up in logcat. Removing that binding in release would leave the fan-out sink calling
 * only the production destinations.
 */
@Module
object AnalyticsModule {

    /**
     * Empty-set contribution to bootstrap the multibinding. Dagger requires at least one
     * contribution to build the set; this ensures the graph compiles even if no one else
     * `@IntoSet`s a sink. Runtime cost: zero — the set is empty.
     */
    @Provides
    @ElementsIntoSet
    fun provideEmptySinks(): Set<AnalyticsSink> = emptySet()

    /**
     * The fan-out sink — one call, N destinations. Exposed via the standard [AnalyticsSink]
     * interface so consumers can't tell whether they're talking to one Firebase sink or a
     * fan-out over five.
     */
    @Provides
    @Singleton
    fun provideAnalyticsSink(sinks: Set<@JvmSuppressWildcards AnalyticsSink>): AnalyticsSink =
        FanOutAnalyticsSink(sinks = sinks)

    /**
     * A convenience debug sink that logs every event to `println`. Feature plugins can
     * contribute this into the set via `@IntoSet` if they want events surfacing in tests
     * or dev builds — see [ProvideDebugSinkForTesting] below.
     *
     * (This binding does *not* @IntoSet itself — that would force every graph to log to
     * stdout. Contribution is opt-in per plugin.)
     */
    @Provides
    @DebugAnalytics
    @Singleton
    fun provideDebugSink(): AnalyticsSink = DebugAnalyticsSink()
}

/**
 * Fan-out sink that delivers every event to every registered destination. Failures in one
 * sink don't stop the others — analytics are not on the critical path, so best-effort is
 * the right posture.
 */
internal class FanOutAnalyticsSink(
    private val sinks: Set<AnalyticsSink>
) : AnalyticsSink {
    override fun log(event: AnalyticsEvent) {
        sinks.forEach { sink ->
            try {
                sink.log(event)
            } catch (t: Throwable) {
                // Don't blow up the caller because a sink misbehaved. In production this
                // would go to a logger; for the course we just swallow.
                System.err.println("AnalyticsSink '${sink::class.simpleName}' threw: ${t.message}")
            }
        }
    }
}

/**
 * A debug sink that just prints events to stdout. Handy for tests and the debug overlay
 * mentioned in the Week 5 doc.
 */
class DebugAnalyticsSink : AnalyticsSink {
    override fun log(event: AnalyticsEvent) {
        println("[Analytics] $event")
    }
}

/** Qualifier so callers who want the raw debug sink can pull it out of the graph. */
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class DebugAnalytics
