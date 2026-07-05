package com.ahmedadeltito.catalog.data.decorator

import kotlin.math.pow

/**
 * Exponential-backoff retry configuration. Kept as a plain data class so tests can construct
 * ultra-fast policies (`baseDelayMillis = 1`) and production can bump the defaults later without
 * touching the decorator itself.
 *
 *   attempt 0 → delay 0                   (the initial call)
 *   attempt n → delay = min(base * mult^(n-1), maxDelayMillis)
 *
 * Reasonable defaults for a mobile client: 3 attempts, 500 ms → 1 s → 2 s, capped at 4 s.
 */
data class RetryPolicy(
    val maxAttempts: Int = 3,
    val baseDelayMillis: Long = 500,
    val maxDelayMillis: Long = 4_000,
    val backoffMultiplier: Double = 2.0
) {
    init {
        require(maxAttempts >= 1) { "maxAttempts must be >= 1, was $maxAttempts" }
        require(baseDelayMillis >= 0) { "baseDelayMillis must be >= 0, was $baseDelayMillis" }
        require(maxDelayMillis >= baseDelayMillis) {
            "maxDelayMillis must be >= baseDelayMillis, was $maxDelayMillis vs $baseDelayMillis"
        }
        require(backoffMultiplier >= 1.0) {
            "backoffMultiplier must be >= 1.0, was $backoffMultiplier"
        }
    }

    /** Millis to wait BEFORE attempt number [attemptIndex] (0-based). */
    fun delayForAttempt(attemptIndex: Int): Long {
        if (attemptIndex <= 0) return 0
        val raw = baseDelayMillis.toDouble() * backoffMultiplier.pow((attemptIndex - 1).toDouble())
        return raw.toLong().coerceAtMost(maxDelayMillis)
    }
}
