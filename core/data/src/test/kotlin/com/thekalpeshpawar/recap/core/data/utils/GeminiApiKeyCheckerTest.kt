package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.data.repository.FakeGeminiNetworkDataSource
import com.thekalpeshpawar.recap.core.model.KeyCheck
import com.thekalpeshpawar.recap.core.network.NetworkError
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GeminiApiKeyCheckerTest {

    private val testKey = "AIzaTestKey1234"

    private val networkDataSource = FakeGeminiNetworkDataSource()

    private fun notRetryable(httpCode: Int) =
        NetworkError.NotRetryable(httpCode = httpCode, reason = null, message = "HTTP $httpCode")

    @Test
    fun `a working key is VALID and is the key that was sent`() = runTest {
        val checker = GeminiApiKeyChecker(networkDataSource)

        assertEquals(KeyCheck.VALID, checker.check(testKey))
        assertEquals(testKey, networkDataSource.lastCheckedKey)
    }

    @Test
    fun `400, 401 and 403 are REJECTED`() = runTest {
        val checker = GeminiApiKeyChecker(networkDataSource)

        listOf(400, 401, 403).forEach { httpCode ->
            networkDataSource.checkKeyError = notRetryable(httpCode)
            assertEquals(KeyCheck.REJECTED, checker.check(testKey), "HTTP $httpCode")
        }
    }

    @Test
    fun `an unreachable Gemini is OFFLINE`() = runTest {
        networkDataSource.checkKeyError = NetworkError.Retryable(httpCode = null, message = "No connection")
        val checker = GeminiApiKeyChecker(networkDataSource)

        assertEquals(KeyCheck.OFFLINE, checker.check(testKey))
    }

    @Test
    fun `a rate-limited key is VALID`() = runTest {
        networkDataSource.checkKeyError = NetworkError.RateLimited(model = null, retryDelay = null)
        val checker = GeminiApiKeyChecker(networkDataSource)

        assertEquals(KeyCheck.VALID, checker.check(testKey))
    }

    @Test
    fun `an unexpected error is rethrown`() = runTest {
        networkDataSource.checkKeyError = notRetryable(404)
        val checker = GeminiApiKeyChecker(networkDataSource)

        assertFailsWith<NetworkError.NotRetryable> { checker.check(testKey) }
    }
}
