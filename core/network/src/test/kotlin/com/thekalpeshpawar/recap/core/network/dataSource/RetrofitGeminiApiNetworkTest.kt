package com.thekalpeshpawar.recap.core.network.dataSource

import com.thekalpeshpawar.recap.core.network.ApiKeyInterceptor
import com.thekalpeshpawar.recap.core.network.GeminiTestData
import com.thekalpeshpawar.recap.core.network.NetworkConfig
import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.TestResourceLoader
import com.thekalpeshpawar.recap.core.network.di.NetworkModule
import com.thekalpeshpawar.recap.core.network.model.interaction.outputText
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

/** [RetrofitGeminiApiNetwork] against a local server: what it sends, and what it returns or throws. */
class RetrofitGeminiApiNetworkTest {

    private lateinit var server: MockWebServer
    private lateinit var json: Json
    private lateinit var dataSource: GeminiNetworkDataSource

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        val config = NetworkConfig(
            baseUrl = server.url("/"),
            connectionTimeout = 5.seconds,
            readTimeout = 5.seconds,
            writeTimeout = 5.seconds,
        )
        json = NetworkModule.provideJson()
        val retrofit = NetworkModule.provideRetrofit(
            networkConfig = config,
            okHttpClient = NetworkModule.provideOkHttpClient(config, ApiKeyInterceptor { null }),
            json = json,
        )
        dataSource = RetrofitGeminiApiNetwork(
            geminiApi = NetworkModule.provideGeminiApi(retrofit),
            geminiFileApi = NetworkModule.provideGeminiFilesApi(retrofit),
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `listModels asks for one model and returns the list`() = runTest {
        server.enqueue(ok(fixture("models_list.json")))

        val response = dataSource.listModels()

        assertEquals("models/gemini-2.5-flash", response.models.single().name)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1beta/models", request.url.encodedPath)
        assertEquals("1", request.url.queryParameter("pageSize"))
    }

    @Test
    fun `listModels throws NotRetryable with the reason for a rejected key`() = runTest {
        server.enqueue(error(400, fixture("error_key_invalid.json")))

        val error = assertFailsWith<NetworkError.NotRetryable> { dataSource.listModels() }

        assertEquals(400, error.httpCode)
        assertEquals("API_KEY_INVALID", error.reason)
    }

    @Test
    fun `createInteraction sends the request as snake case JSON and returns the answer`() = runTest {
        server.enqueue(ok(fixture("interaction_processing.json")))

        val response = dataSource.createInteraction(GeminiTestData.fakeProcessingRequest())

        val answer = json.parseToJsonElement(response.outputText()).jsonObject
        assertEquals(setOf("transcript", "title", "summary"), answer.keys)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1beta/interactions", request.url.encodedPath)
        val body = request.body!!.utf8()
        assertTrue("\"store\":false" in body)
        assertTrue("\"generation_config\":{\"thinking_level\":\"low\"}" in body)
        assertTrue("\"response_format\":{\"type\":\"text\",\"mime_type\":\"application/json\"" in body)
        assertTrue("\"uri\":\"${GeminiTestData.TEST_FILE_URI}\",\"mime_type\":\"audio/mp4\"" in body)
        assertFalse("null" in body)
        assertFalse("mimeType" in body)
    }

    @Test
    fun `createInteraction throws NotRetryable when the interaction did not complete`() = runTest {
        server.enqueue(ok("""{"status":"failed","steps":[]}"""))

        val error = assertFailsWith<NetworkError.NotRetryable> {
            dataSource.createInteraction(GeminiTestData.fakeSummaryRequest())
        }

        assertEquals(200, error.httpCode)
        assertEquals("failed", error.reason)
    }

    @Test
    fun `createInteraction throws NotRetryable with 403 when the audio file was deleted`() = runTest {
        server.enqueue(error(403, fixture("error_file_deleted.json")))

        val error = assertFailsWith<NetworkError.NotRetryable> {
            dataSource.createInteraction(GeminiTestData.fakeProcessingRequest())
        }

        assertEquals(403, error.httpCode)
        assertTrue(error.message!!.startsWith("You do not have permission to access the File"))
    }

    @Test
    fun `createInteraction throws RateLimited naming the requested model`() = runTest {
        server.enqueue(error(429, """{"error":{"code":429,"status":"RESOURCE_EXHAUSTED","message":"quota"}}"""))

        val error = assertFailsWith<NetworkError.RateLimited> {
            dataSource.createInteraction(GeminiTestData.fakeSummaryRequest(model = "gemini-3.8-flash"))
        }

        assertEquals("gemini-3.8-flash", error.model)
    }

    @Test
    fun `uploadAudio sends a file larger than a chunk in chunks and returns the uploaded file`() = runTest {
        val file = GeminiTestData.fakeAudioFile(10)
        server.enqueue(uploadStart(chunkSize = 4))
        server.enqueue(ok())
        server.enqueue(ok())
        server.enqueue(ok(fixture("upload_finalize.json")))

        val uploaded = dataSource.uploadAudio(file)

        assertEquals(GeminiTestData.TEST_FILE_URI, uploaded.uri)
        assertEquals(Instant.parse("2026-10-19T12:25:07.400781552Z"), uploaded.expiresAt)

        val start = server.takeRequest()
        assertEquals("POST", start.method)
        assertEquals("/upload/v1beta/files", start.url.encodedPath)
        assertEquals("resumable", start.headers["X-Goog-Upload-Protocol"])
        assertEquals("start", start.headers["X-Goog-Upload-Command"])
        assertEquals("10", start.headers["X-Goog-Upload-Header-Content-Length"])
        assertEquals("audio/mp4", start.headers["X-Goog-Upload-Header-Content-Type"])
        assertEquals("""{"file":{"display_name":"${file.name}"}}""", start.body!!.utf8())

        val chunks = List(3) { server.takeRequest() }
        assertEquals(listOf("upload", "upload", "upload, finalize"), chunks.map { it.command() })
        assertEquals(listOf(0L, 4L, 8L), chunks.map { it.offset() })
        assertEquals(listOf(4, 4, 2), chunks.map { it.body!!.size })
        assertContentEquals(GeminiTestData.fakeAudioBytes(10), joinedBodies(chunks))
    }

    @Test
    fun `uploadAudio sends a file of exactly two chunks as one chunk and a full finalize`() = runTest {
        server.enqueue(uploadStart(chunkSize = 4))
        server.enqueue(ok())
        server.enqueue(ok(fixture("upload_finalize.json")))

        dataSource.uploadAudio(GeminiTestData.fakeAudioFile(8))

        assertEquals(3, server.requestCount)
        server.takeRequest()
        val chunks = List(2) { server.takeRequest() }
        assertEquals(listOf("upload", "upload, finalize"), chunks.map { it.command() })
        assertEquals(listOf(0L, 4L), chunks.map { it.offset() })
        assertEquals(listOf(4, 4), chunks.map { it.body!!.size })
    }

    @Test
    fun `uploadAudio sends a file smaller than the 8 MiB fallback chunk in one finalize`() = runTest {
        server.enqueue(uploadStart(chunkSize = null))
        server.enqueue(ok(fixture("upload_finalize.json")))

        dataSource.uploadAudio(GeminiTestData.fakeAudioFile(3))

        assertEquals(2, server.requestCount)
        server.takeRequest()
        val finalize = server.takeRequest()
        assertEquals("upload, finalize", finalize.command())
        assertEquals(0L, finalize.offset())
        assertContentEquals(GeminiTestData.fakeAudioBytes(3), finalize.body!!.toByteArray())
    }

    @Test
    fun `uploadAudio throws NotRetryable when the expiration time cannot be read`() = runTest {
        server.enqueue(uploadStart(chunkSize = 4))
        server.enqueue(ok(fixture("upload_finalize.json").replace("2026-10-19T12:25:07.400781552Z", "not a time")))

        assertFailsWith<NetworkError.NotRetryable> { dataSource.uploadAudio(GeminiTestData.fakeAudioFile(3)) }
    }

    @Test
    fun `uploadAudio throws NotRetryable when the start response has no upload URL`() = runTest {
        server.enqueue(uploadStart(chunkSize = 4, uploadUrl = null))

        assertFailsWith<NetworkError.NotRetryable> { dataSource.uploadAudio(GeminiTestData.fakeAudioFile(10)) }

        assertEquals(1, server.requestCount)
    }

    @Test
    fun `uploadAudio throws NotRetryable with the reason when the key is rejected at start`() = runTest {
        server.enqueue(error(400, fixture("error_key_invalid.json")))

        val error = assertFailsWith<NetworkError.NotRetryable> {
            dataSource.uploadAudio(GeminiTestData.fakeAudioFile(10))
        }

        assertEquals("API_KEY_INVALID", error.reason)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun `uploadAudio throws Retryable and stops when a chunk fails`() = runTest {
        server.enqueue(uploadStart(chunkSize = 4))
        server.enqueue(ok())
        server.enqueue(error(503))

        val error = assertFailsWith<NetworkError.Retryable> {
            dataSource.uploadAudio(GeminiTestData.fakeAudioFile(10))
        }

        assertEquals(503, error.httpCode)
        assertEquals(3, server.requestCount)
    }

    @Test
    fun `deleteFile sends DELETE to the file URI`() = runTest {
        server.enqueue(ok("{}"))
        val fileUri = server.url("/v1beta/files/1fnchtq4pez2").toString()

        dataSource.deleteFile(fileUri)

        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("/v1beta/files/1fnchtq4pez2", request.url.encodedPath)
    }

    @Test
    fun `deleteFile returns normally when the file is already gone`() = runTest {
        server.enqueue(error(403, """{"error":{"code":403,"message":"gone","status":"PERMISSION_DENIED"}}"""))

        dataSource.deleteFile(server.url("/v1beta/files/1fnchtq4pez2").toString())
    }

    @Test
    fun `deleteFile throws Retryable for a server error`() = runTest {
        server.enqueue(error(500))

        assertFailsWith<NetworkError.Retryable> {
            dataSource.deleteFile(server.url("/v1beta/files/1fnchtq4pez2").toString())
        }
    }

    private fun fixture(name: String): String = TestResourceLoader("gemini/$name").content

    private fun ok(content: String? = null): MockResponse = response(200, content)

    private fun error(code: Int, content: String? = null): MockResponse = response(code, content)

    private fun response(code: Int, content: String?): MockResponse =
        MockResponse.Builder().code(code).apply { if (content != null) body(content) }.build()

    private fun uploadStart(chunkSize: Long?, uploadUrl: String? = UPLOAD_PATH): MockResponse =
        MockResponse.Builder().code(200).apply {
            uploadUrl?.let { addHeader("x-goog-upload-url", it) }
            chunkSize?.let { addHeader("x-goog-upload-chunk-granularity", it.toString()) }
        }.build()

    private fun RecordedRequest.command(): String? = headers["X-Goog-Upload-Command"]

    private fun RecordedRequest.offset(): Long? = headers["X-Goog-Upload-Offset"]?.toLongOrNull()

    private fun joinedBodies(requests: List<RecordedRequest>): ByteArray =
        Buffer().apply { requests.forEach { write(it.body!!) } }.readByteArray()

    private companion object {
        const val UPLOAD_PATH = "/upload/v1beta/files?upload_id=test"
    }
}
