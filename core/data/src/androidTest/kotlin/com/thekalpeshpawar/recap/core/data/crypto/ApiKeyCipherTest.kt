package com.thekalpeshpawar.recap.core.data.crypto

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.security.KeyStore
import javax.crypto.AEADBadTagException
import kotlin.test.assertFailsWith

class ApiKeyCipherTest {

    private val apiKey = "AIzaSyTestKey0123456789abcdefghijklmnop"

    private val cipher = ApiKeyCipher()

    @After
    fun tearDown() {
        KeyStore.getInstance(ApiKeyCipher.KEYSTORE_PROVIDER)
            .apply { load(null) }
            .deleteEntry(ApiKeyCipher.KEY_NAME)
    }

    @Test
    fun decryptReturnsTheEncryptedKey() {
        val encryptedKey = cipher.encrypt(apiKey)
        assertEquals(apiKey, cipher.decrypt(encrypted = encryptedKey))
    }

    @Test
    fun ciphertextDoesNotContainThePlainKey() {
        val encrypted = cipher.encrypt(apiKey)

        assertFalse(
            encrypted.cipherText.decodeToString(throwOnInvalidSequence = false).contains(apiKey)
        )
    }

    @Test
    fun decryptOfChangedCiphertextThrows() {
        val encrypted = cipher.encrypt(apiKey)
        val changed = encrypted.cipherText.copyOf().apply {
            this[0] = (this[0].toInt() xor 1).toByte()
        }

        assertFailsWith<AEADBadTagException> {
            cipher.decrypt(EncryptedKey(cipherText = changed, iv = encrypted.iv))
        }
    }
}
