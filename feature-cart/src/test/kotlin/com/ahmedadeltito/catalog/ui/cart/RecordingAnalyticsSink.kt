package com.ahmedadeltito.catalog.ui.cart

import com.ahmedadeltito.catalog.analytics.api.AnalyticsEvent
import com.ahmedadeltito.catalog.analytics.api.AnalyticsSink

/**
 * A test-only sink that records every logged [AnalyticsEvent] so assertions can walk the
 * exact sequence. The `events` list is exposed as an immutable snapshot — tests should
 * always read `sink.events.toList()` when comparing to be resilient to concurrent writes.
 */
class RecordingAnalyticsSink : AnalyticsSink {

    private val _events = mutableListOf<AnalyticsEvent>()

    val events: List<AnalyticsEvent> get() = _events.toList()

    override fun log(event: AnalyticsEvent) {
        _events += event
    }
}
