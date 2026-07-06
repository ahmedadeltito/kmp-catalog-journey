package com.ahmedadeltito.catalog.analytics.api

/**
 * The port every feature calls to emit an analytics event. Concrete sinks (Firebase,
 * Amplitude, Datadog, a debug logger) implement this and are collected together by
 * `:analytics-plugin`'s `AnalyticsModule` via Dagger's `@IntoSet` multibinding.
 *
 * ### Why a fan-out pattern
 *
 * A single app can want events sent to multiple destinations — Firebase for BI, Datadog
 * for engineering, a debug logger for the "recent events" overlay in dev builds. The
 * `@IntoSet` multibinding pattern makes that additive: every implementation registers
 * itself, the fan-out sink delivers each event to every registered destination.
 *
 * ### The interface is tiny on purpose
 *
 * `log(AnalyticsEvent)`. That's it. Sink implementations decide how to serialise, batch,
 * or drop events. Features never have to know that Firebase wants strings and Amplitude
 * wants JSON — the [AnalyticsEvent] hierarchy is the neutral wire format.
 */
interface AnalyticsSink {
    fun log(event: AnalyticsEvent)
}
