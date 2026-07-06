package com.ahmedadeltito.catalog.analytics.plugin

import com.ahmedadeltito.catalog.analytics.api.AnalyticsEvent
import com.ahmedadeltito.catalog.analytics.api.AnalyticsSink
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * The fan-out sink is what makes @IntoSet-based analytics wiring safe to trust: every
 * event goes to every destination, and a misbehaving destination doesn't cascade.
 */
class FanOutAnalyticsSinkTest {

    @Test
    fun `delivers every event to every registered sink in order`() {
        val a = Recording()
        val b = Recording()
        val fanOut = FanOutAnalyticsSink(sinks = setOf(a, b))
        val event1 = AnalyticsEvent.ScreenViewed(screen = "cart")
        val event2 = AnalyticsEvent.ProductViewed(productId = "prod-1")

        fanOut.log(event1)
        fanOut.log(event2)

        assertThat(a.events).containsExactly(event1, event2).inOrder()
        assertThat(b.events).containsExactly(event1, event2).inOrder()
    }

    @Test
    fun `swallows one sink's failure so the rest still receive the event`() {
        val flaky = object : AnalyticsSink {
            override fun log(event: AnalyticsEvent) {
                error("boom")
            }
        }
        val good = Recording()
        val fanOut = FanOutAnalyticsSink(sinks = setOf(flaky, good))
        val event = AnalyticsEvent.ScreenViewed(screen = "list")

        // The flaky sink throws inside log(); the fan-out must swallow so the good sink
        // still gets the event. If this test crashes, the fan-out contract is broken.
        fanOut.log(event)

        assertThat(good.events).containsExactly(event)
    }

    @Test
    fun `handles empty sink set gracefully`() {
        val fanOut = FanOutAnalyticsSink(sinks = emptySet())
        // Should not throw — the bootstrap contribution `@ElementsIntoSet emptySet()` on
        // the Dagger module produces an empty set when no other module contributes.
        fanOut.log(AnalyticsEvent.ScreenViewed(screen = "home"))
    }

    private class Recording : AnalyticsSink {
        val events = mutableListOf<AnalyticsEvent>()
        override fun log(event: AnalyticsEvent) {
            events += event
        }
    }
}
