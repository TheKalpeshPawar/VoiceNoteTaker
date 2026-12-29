package com.thekalpeshpawar.recap.core.data.repository.impl

import androidx.datastore.core.DataStore
import com.google.protobuf.ByteString
import com.google.protobuf.kotlin.toByteString
import com.thekalpeshpawar.recap.core.common.dispatchers.Dispatcher
import com.thekalpeshpawar.recap.core.common.dispatchers.RecapDispatchers
import com.thekalpeshpawar.recap.core.data.crypto.ApiKeyCipher
import com.thekalpeshpawar.recap.core.data.crypto.EncryptedKey
import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.datastore.StoredApiKey
import com.thekalpeshpawar.recap.core.datastore.copy
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.network.ApiKeyProvider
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

/**
 * [ApiKeyRepository] that stores the key Keystore-encrypted in DataStore and keeps the decrypted key in memory.
 */
@Singleton
class KeystoreApiKeyRepository @Inject constructor(
    private val keyDataStore: DataStore<StoredApiKey>,
    private val apiKeyCipher: ApiKeyCipher,
    @param:Dispatcher(RecapDispatchers.IO) private val ioDispatcher: CoroutineDispatcher,
) : ApiKeyRepository, ApiKeyProvider {

    private val mutex = Mutex()
    @Volatile private var loaded: Boolean = false
    @Volatile private var cachedKey: String? = null

    override val keyState: Flow<ApiKeyState> = keyDataStore.data.map { stored ->
        decryptStored(stored)?.let { key -> ApiKeyState.Present(key.takeLast(4)) } ?: ApiKeyState.Absent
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
                keyDataStore.updateData {
                    it.copy {
                        ciphertext = encryptedKey.cipherText.toByteString()
                        iv = encryptedKey.iv.toByteString()
                    }
                }
                cachedKey = key
                loaded = true
            }
        }
    }

    override suspend fun removeKey() {
        mutex.withLock {
            keyDataStore.updateData {
                it.copy {
                    ciphertext = ByteString.EMPTY
                    iv = ByteString.EMPTY
                }
            }
            cachedKey = null
            loaded = false
        }
    }

    private suspend fun readStoreKey(): String? {
        return withContext(ioDispatcher) {
            decryptStored(keyDataStore.data.first())
        }
    }

    /** Decrypts the key in [stored]; null when none is stored or it cannot be decrypted. */
    private fun decryptStored(stored: StoredApiKey): String? {
        val apiKeyCipherText = stored.ciphertext
        val apiKeyIv = stored.iv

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
