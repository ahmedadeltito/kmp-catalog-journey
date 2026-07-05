package com.ahmedadeltito.catalog.data.decorator

import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test

class RetryPolicyTest {

    @Test
    fun `attempt 0 has no delay`() {
        val p = RetryPolicy(baseDelayMillis = 500, maxDelayMillis = 4000, backoffMultiplier = 2.0)
        assertThat(p.delayForAttempt(0)).isEqualTo(0)
    }

    @Test
    fun `attempts 1 and beyond grow exponentially`() {
        val p = RetryPolicy(baseDelayMillis = 500, maxDelayMillis = 8_000, backoffMultiplier = 2.0)
        assertThat(p.delayForAttempt(1)).isEqualTo(500)   // 500 * 2^0
        assertThat(p.delayForAttempt(2)).isEqualTo(1_000) // 500 * 2^1
        assertThat(p.delayForAttempt(3)).isEqualTo(2_000) // 500 * 2^2
    }

    @Test
    fun `delay is capped at maxDelayMillis`() {
        val p = RetryPolicy(baseDelayMillis = 500, maxDelayMillis = 1_500, backoffMultiplier = 2.0)
        assertThat(p.delayForAttempt(10)).isEqualTo(1_500)
    }

    @Test
    fun `rejects invalid config`() {
        assertThrows(IllegalArgumentException::class.java) { RetryPolicy(maxAttempts = 0) }
        assertThrows(IllegalArgumentException::class.java) { RetryPolicy(baseDelayMillis = -1) }
        assertThrows(IllegalArgumentException::class.java) {
            RetryPolicy(baseDelayMillis = 1_000, maxDelayMillis = 500)
        }
        assertThrows(IllegalArgumentException::class.java) { RetryPolicy(backoffMultiplier = 0.5) }
    }
}
