package com.thekalpeshpawar.recap.core.data.repository.impl

import androidx.datastore.core.DataStore
import com.google.protobuf.ByteString
import com.google.protobuf.kotlin.toByteString
import com.thekalpeshpawar.recap.core.common.dispatchers.Dispatcher
import com.thekalpeshpawar.recap.core.common.dispatchers.RecapDispatchers
import com.thekalpeshpawar.recap.core.data.crypto.ApiKeyCipher
import com.thekalpeshpawar.recap.core.data.crypto.EncryptedKey
import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.datastore.RecapPreferences
import com.thekalpeshpawar.recap.core.datastore.copy
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.KeyCheck
import com.thekalpeshpawar.recap.core.network.ApiKeyProvider
import com.thekalpeshpawar.recap.core.network.NetworkError
import com.thekalpeshpawar.recap.core.network.dataSource.GeminiNetworkDataSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.ProviderException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KeystoreApiKeyRepository @Inject constructor(
    private val preferencesDataStore: DataStore<RecapPreferences>,
    private val apiKeyCipher: ApiKeyCipher,
    private val geminiNetworkDataSource: GeminiNetworkDataSource,
    @param:Dispatcher(RecapDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : ApiKeyRepository, ApiKeyProvider {

    private val mutex = Mutex()
    @Volatile private var loaded: Boolean = false
    @Volatile private var cachedKey: String? = null

    override val keyState: Flow<ApiKeyState> = preferencesDataStore.data.map { prefs ->
        decryptStored(prefs)?.let { key -> ApiKeyState.Present(key.takeLast(4)) } ?: ApiKeyState.Absent
    }.distinctUntilChanged()
        .flowOn(ioDispatcher)

    override fun keyForRequest(): String? {
        return if (loaded) cachedKey
        else runBlocking { currentKey() }
    }

    override suspend fun currentKey(): String? {
        return mutex.withLock {
            if (!loaded) {
                cachedKey = readStoreKey()
                loaded = true
            }
            cachedKey
        }
    }

    override suspend fun saveKey(key: String) {
        mutex.withLock {
            withContext(ioDispatcher) {
                val encryptedKey = apiKeyCipher.encrypt(key)
                preferencesDataStore.updateData {
                    it.copy {
                        apiKeyCiphertext = encryptedKey.cipherText.toByteString()
                        apiKeyIv = encryptedKey.iv.toByteString()
                    }
                }
                cachedKey = key
                loaded = true
            }
        }
    }

    override suspend fun removeKey() {
        mutex.withLock {
            preferencesDataStore.updateData {
                it.copy {
                    apiKeyCiphertext = ByteString.EMPTY
                    apiKeyIv = ByteString.EMPTY
                }
            }
            cachedKey = null
            loaded = false
        }
    }

    override suspend fun checkKey(key: String): KeyCheck {
        try {
            geminiNetworkDataSource.checkKey(key)
            return KeyCheck.VALID
        } catch (e: NetworkError.NotRetryable) {
            when (e.httpCode) {
                400, 401, 403 -> return KeyCheck.REJECTED
                else -> throw e
            }
        } catch (_: NetworkError.Retryable) {
            return KeyCheck.OFFLINE
        } catch (_: NetworkError.RateLimited) {
            return KeyCheck.VALID
        }
    }

    private suspend fun readStoreKey(): String? {
        return withContext(ioDispatcher) {
            decryptStored(preferencesDataStore.data.first())
        }
    }

    /** Decrypts the key stored in [preferences]; null when none is stored or it cannot be decrypted. */
    private fun decryptStored(preferences: RecapPreferences): String? {
        val apiKeyCipherText = preferences.apiKeyCiphertext
        val apiKeyIv = preferences.apiKeyIv

        if (apiKeyCipherText.isEmpty || apiKeyIv.isEmpty) return null

        val encryptedKey = EncryptedKey(
            cipherText = apiKeyCipherText.toByteArray(),
            iv = apiKeyIv.toByteArray()
        )
        return try {
            apiKeyCipher.decrypt(encryptedKey)
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: ProviderException) {
            null
        }
    }
}
