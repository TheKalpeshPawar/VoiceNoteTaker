package com.thekalpeshpawar.recap.core.network.di

import com.thekalpeshpawar.recap.core.network.ApiKeyInterceptor
import com.thekalpeshpawar.recap.core.network.NetworkConfig
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Before
import org.junit.Test
import retrofit2.http.GET
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NetworkModuleTest {

    @Serializable
    private data class PingResponse(val ok: Boolean)

    private interface PingApi {
        @GET("v1beta/ping")
        suspend fun ping(): PingResponse
    }

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `requests go to the configured base url`() = runTest {

        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("""{"ok": true}""")
                .build()
        )

        val config = NetworkConfig(baseUrl = server.url("/"))

        val retrofit = NetworkModule.provideRetrofit(
            networkConfig = config,
            okHttpClient = NetworkModule.provideOkHttpClient(
                config,
                ApiKeyInterceptor { null }
            ),
            json = NetworkModule.provideJson()
        )

        val api = retrofit.create(PingApi::class.java)

        val response = api.ping()

        assertTrue(response.ok)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1beta/ping", request.url.encodedPath)
    }
}
