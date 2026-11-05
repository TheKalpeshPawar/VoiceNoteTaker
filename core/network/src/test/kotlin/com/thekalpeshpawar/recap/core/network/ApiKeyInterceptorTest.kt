package com.thekalpeshpawar.recap.core.network

import com.thekalpeshpawar.recap.core.network.utils.GeminiHeaders
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class ApiKeyInterceptorTest {

    lateinit var mockServer: MockWebServer

    private val header = GeminiHeaders.API_KEY
    private val savedKey = "saved-key"

    private val explicitKey = "typed-key"

    private val baseUrl = "/v1beta/models"

    @Before
    fun setUp() {
        mockServer = MockWebServer()
        mockServer.start()
    }

    @After
    fun tearDown() {
        mockServer.close()
    }

    @Test
    fun `the key is added`() = runTest {
        // GIVEN
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(ApiKeyInterceptor { savedKey }).build()

        mockServer.enqueue(
            MockResponse(200)
        )
        // WHEN
        val request = Request.Builder().url(mockServer.url(baseUrl)).build()

        okHttpClient.newCall(request).execute().close()

        val response = mockServer.takeRequest().headers[header]

        // THEN
        assertEquals(savedKey, response)
    }

    @Test
    fun `an explicit header is sent when passed`() = runTest {
        // GIVEN
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(ApiKeyInterceptor { savedKey }).build()
        mockServer.enqueue(
            MockResponse(200)
        )
        // WHEN
        val request = Request.Builder()
            .url(
                mockServer.url(baseUrl)
            ).header(header, explicitKey)
            .build()

        okHttpClient.newCall(request).execute().close()

        val response = mockServer.takeRequest().headers[header]

        // THEN
        assertEquals(explicitKey, response)
    }

    @Test
    fun `no header is sent when there is no key`() = runTest {
        // GIVEN
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(ApiKeyInterceptor { null }).build()

        mockServer.enqueue(
            MockResponse(200)
        )
        // WHEN
        val request = Request.Builder().url(mockServer.url(baseUrl)).build()

        okHttpClient.newCall(request).execute().close()

        val response = mockServer.takeRequest().headers[header]

        // THEN
        assertNull(response)
    }
}
