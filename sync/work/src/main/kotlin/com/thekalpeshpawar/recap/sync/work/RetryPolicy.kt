package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.model.RetryStrategy
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

object RetryPolicy {

    const val MAX_TRANSIENT_FAILURES = 5
    val MAX_DELAY = 5.hours

    fun transientDelay(
        strategy: RetryStrategy,
        failures: Int
    ): Duration? {
        if (failures >= MAX_TRANSIENT_FAILURES) return null

        return when (strategy) {
            RetryStrategy.OFF -> null
            RetryStrategy.FIXED -> 1.minutes
            RetryStrategy.LINEAR -> minOf(30.seconds * failures, MAX_DELAY)
            RetryStrategy.EXPONENTIAL -> minOf(30.seconds * (1 shl (failures - 1)), MAX_DELAY)
        }
    }

    fun rateLimitDelay(retryDelay: Duration?): Duration =
        minOf(retryDelay ?: 1.hours, MAX_DELAY)
}
