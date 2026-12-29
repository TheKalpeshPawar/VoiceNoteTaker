package com.thekalpeshpawar.recap.sync.work

import com.thekalpeshpawar.recap.core.model.RetryStrategy
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RetryPolicyTest {

    @Test
    fun `off never retries`() {
        assertNull(RetryPolicy.transientDelay(RetryStrategy.OFF, failures = 1))
    }

    @Test
    fun `fixed waits one minute every time`() {
        assertEquals(1.minutes, RetryPolicy.transientDelay(RetryStrategy.FIXED, failures = 1))
        assertEquals(1.minutes, RetryPolicy.transientDelay(RetryStrategy.FIXED, failures = 4))
    }

    @Test
    fun `linear waits thirty seconds longer each time`() {
        assertEquals(30.seconds, RetryPolicy.transientDelay(RetryStrategy.LINEAR, failures = 1))
        assertEquals(60.seconds, RetryPolicy.transientDelay(RetryStrategy.LINEAR, failures = 2))
        assertEquals(2.minutes, RetryPolicy.transientDelay(RetryStrategy.LINEAR, failures = 4))
    }

    @Test
    fun `exponential doubles from thirty seconds`() {
        val delays = (1..4).map { RetryPolicy.transientDelay(RetryStrategy.EXPONENTIAL, failures = it) }

        assertEquals(listOf(30.seconds, 1.minutes, 2.minutes, 4.minutes), delays)
    }

    @Test
    fun `the fifth failure ends the retries for every strategy`() {
        RetryStrategy.entries.forEach { strategy ->
            assertNull(RetryPolicy.transientDelay(strategy, failures = RetryPolicy.MAX_TRANSIENT_FAILURES), strategy.name)
        }
    }

    @Test
    fun `a rate limit waits the delay Gemini asks for, an hour without one, at most five hours`() {
        assertEquals(37.seconds, RetryPolicy.rateLimitDelay(37.seconds))
        assertEquals(1.hours, RetryPolicy.rateLimitDelay(null))
        assertEquals(5.hours, RetryPolicy.rateLimitDelay(10.hours))
    }
}
