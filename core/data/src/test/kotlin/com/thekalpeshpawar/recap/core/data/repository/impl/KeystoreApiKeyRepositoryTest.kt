package com.thekalpeshpawar.recap.core.data.repository.impl

import com.google.protobuf.kotlin.toByteString
import com.thekalpeshpawar.recap.core.data.crypto.ApiKeyCipher
import com.thekalpeshpawar.recap.core.data.crypto.EncryptedKey
import com.thekalpeshpawar.recap.core.data.repository.FakeDataStore
import com.thekalpeshpawar.recap.core.data.repository.FakeGeminiNetworkDataSource
import com.thekalpeshpawar.recap.core.datastore.RecapPreferences
import com.thekalpeshpawar.recap.core.datastore.copy
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.KeyCheck
import com.thekalpeshpawar.recap.core.network.NetworkError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import javax.crypto.AEADBadTagException
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class KeystoreApiKeyRepositoryTest {

    private val testKey = "AIzaTestKey1234"
    private val testIv = byteArrayOf(1, 2, 3)

    private val dataStore = FakeDataStore(RecapPreferences.getDefaultInstance())
    private val apiKeyCipher: ApiKeyCipher = mock()
    private val networkDataSource = FakeGeminiNetworkDataSource()

    @Before
    fun setUp() {
        whenever(apiKeyCipher.encrypt(any())).thenAnswer { invocation ->
            val plain = invocation.getArgument<String>(0)
            EncryptedKey(cipherText = plain.reversed().encodeToByteArray(), iv = testIv)
        }
        whenever(apiKeyCipher.decrypt(any())).thenAnswer { invocation ->
            val encrypted = invocation.getArgument<EncryptedKey>(0)
            encrypted.cipherText.decodeToString().reversed()
        }
    }

    private fun TestScope.createRepository() = KeystoreApiKeyRepository(
        preferencesDataStore = dataStore,
        apiKeyCipher = apiKeyCipher,
        geminiNetworkDataSource = networkDataSource,
        ioDispatcher = StandardTestDispatcher(testScheduler),
    )

    private suspend fun storeEncryptedKey(key: String) {
        dataStore.updateData {
            it.copy {
                apiKeyCiphertext = key.reversed().encodeToByteArray().toByteString()
                apiKeyIv = testIv.toByteString()
            }
        }
    }

    private fun notRetryable(httpCode: Int) =
        NetworkError.NotRetryable(httpCode = httpCode, reason = null, message = "HTTP $httpCode")

    @Test
    fun `saving stores only the encrypted key`() = runTest {
        val repository = createRepository()

        repository.saveKey(testKey)

        val stored = dataStore.data.first()
        assertContentEquals(testKey.reversed().encodeToByteArray(), stored.apiKeyCiphertext.toByteArray())
        assertContentEquals(testIv, stored.apiKeyIv.toByteArray())
        assertFalse(stored.apiKeyCiphertext.toByteArray().contentEquals(testKey.encodeToByteArray()))
    }

    @Test
    fun `a saved key is returned`() = runTest {
        val repository = createRepository()

        repository.saveKey(testKey)

        assertEquals(testKey, repository.currentKey())
    }

    @Test
    fun `removing the key clears the store and the cache`() = runTest {
        val repository = createRepository()
        repository.saveKey(testKey)

        repository.removeKey()

        assertNull(repository.currentKey())
        val stored = dataStore.data.first()
        assertTrue(stored.apiKeyCiphertext.isEmpty)
        assertTrue(stored.apiKeyIv.isEmpty)
    }

    @Test
    fun `a key stored before the repository existed is loaded`() = runTest {
        storeEncryptedKey(testKey)
        val repository = createRepository()

        assertEquals(testKey, repository.currentKey())
    }

    @Test
    fun `the stored key is decrypted only once`() = runTest {
        storeEncryptedKey(testKey)
        val repository = createRepository()

        repository.currentKey()
        repository.currentKey()

        verify(apiKeyCipher, times(1)).decrypt(any())
    }

    @Test
    fun `no stored key gives null without decrypting`() = runTest {
        val repository = createRepository()

        assertNull(repository.currentKey())
        verify(apiKeyCipher, never()).decrypt(any())
    }

    @Test
    fun `a key that cannot be decrypted counts as absent`() = runTest {
        storeEncryptedKey(testKey)
        whenever(apiKeyCipher.decrypt(any())).thenAnswer { throw AEADBadTagException() }
        val repository = createRepository()

        assertNull(repository.currentKey())
    }

    @Test
    fun `keyState follows the stored key`() = runTest {
        val repository = createRepository()

        assertEquals(ApiKeyState.Absent, repository.keyState.first())

        repository.saveKey(testKey)
        assertEquals(ApiKeyState.Present("1234"), repository.keyState.first())

        repository.removeKey()
        assertEquals(ApiKeyState.Absent, repository.keyState.first())
    }

    @Test
    fun `keyState is absent when the stored key cannot be decrypted`() = runTest {
        storeEncryptedKey(testKey)
        whenever(apiKeyCipher.decrypt(any())).thenAnswer { throw AEADBadTagException() }
        val repository = createRepository()

        assertEquals(ApiKeyState.Absent, repository.keyState.first())
    }

    @Test
    fun `checkKey sends the key and returns VALID on success without saving it`() = runTest {
        val repository = createRepository()

        assertEquals(KeyCheck.VALID, repository.checkKey(testKey))
        assertEquals(testKey, networkDataSource.lastCheckedKey)
        assertTrue(dataStore.data.first().apiKeyCiphertext.isEmpty)
    }

    @Test
    fun `checkKey returns REJECTED for 400, 401 and 403`() = runTest {
        val repository = createRepository()

        listOf(400, 401, 403).forEach { httpCode ->
            networkDataSource.checkKeyError = notRetryable(httpCode)
            assertEquals(KeyCheck.REJECTED, repository.checkKey(testKey), "HTTP $httpCode")
        }
    }

    @Test
    fun `checkKey returns OFFLINE when Gemini cannot be reached`() = runTest {
        networkDataSource.checkKeyError = NetworkError.Retryable(httpCode = null, message = "No connection")
        val repository = createRepository()

        assertEquals(KeyCheck.OFFLINE, repository.checkKey(testKey))
    }

    @Test
    fun `checkKey returns VALID when the key is rate limited`() = runTest {
        networkDataSource.checkKeyError = NetworkError.RateLimited(model = null, retryDelay = null)
        val repository = createRepository()

        assertEquals(KeyCheck.VALID, repository.checkKey(testKey))
    }

    @Test
    fun `checkKey rethrows an unexpected error`() = runTest {
        networkDataSource.checkKeyError = notRetryable(404)
        val repository = createRepository()

        assertFailsWith<NetworkError.NotRetryable> { repository.checkKey(testKey) }
    }

    @Test
    fun `keyForRequest loads the stored key once on the first request`() {
        runBlocking { storeEncryptedKey(testKey) }
        val repository = KeystoreApiKeyRepository(
            preferencesDataStore = dataStore,
            apiKeyCipher = apiKeyCipher,
            geminiNetworkDataSource = networkDataSource,
            ioDispatcher = UnconfinedTestDispatcher(),
        )

        assertEquals(testKey, repository.keyForRequest())
        assertEquals(testKey, repository.keyForRequest())
        verify(apiKeyCipher, times(1)).decrypt(any())
    }
}
