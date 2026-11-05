package com.thekalpeshpawar.recap.core.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ApiKeyCipher @Inject constructor() {

    companion object {
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"

        const val KEY_NAME = "recap_api_key"

        const val ALGORITHM = KeyProperties.KEY_ALGORITHM_AES

        const val BLOCK_MODE = KeyProperties.BLOCK_MODE_GCM

        const val PADDING = KeyProperties.ENCRYPTION_PADDING_NONE

        const val TRANSFORMATION = "$ALGORITHM/$BLOCK_MODE/$PADDING"

        const val KEY_SIZE = 256
    }

    fun encrypt(plain: String): EncryptedKey {
        val key = getKeyStoreKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)

        val cipherText = cipher.doFinal(plain.encodeToByteArray())
        val iv = cipher.iv

        return EncryptedKey(
            cipherText = cipherText,
            iv = iv
        )
    }

    fun decrypt(encrypted: EncryptedKey): String {
        val key = getKeyStoreKey()

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            key,
            GCMParameterSpec(128, encrypted.iv)
        )
        return cipher.doFinal(encrypted.cipherText).decodeToString()
    }

    private fun getKeyStoreKey(): SecretKey {
        val secretKey = KeyStore.getInstance(KEYSTORE_PROVIDER).apply {
            load(null)
        }.getKey(KEY_NAME, null)?.let { key ->
            key as SecretKey
        } ?: KeyGenerator.getInstance(
            ALGORITHM,
            KEYSTORE_PROVIDER
        ).apply {
            val specs = KeyGenParameterSpec.Builder(
                KEY_NAME,
                KeyProperties.PURPOSE_ENCRYPT or
                        KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(BLOCK_MODE)
                .setEncryptionPaddings(PADDING)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(KEY_SIZE)
                .build()

            this.init(specs)
        }.generateKey()

        return secretKey
    }
}
