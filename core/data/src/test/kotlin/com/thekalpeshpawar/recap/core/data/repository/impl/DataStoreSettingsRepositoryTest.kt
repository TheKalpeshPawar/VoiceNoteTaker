package com.thekalpeshpawar.recap.core.data.repository.impl

import com.google.protobuf.kotlin.toByteString
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.data.repository.FakeDataStore
import com.thekalpeshpawar.recap.core.datastore.RecapPreferences
import com.thekalpeshpawar.recap.core.datastore.copy
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class DataStoreSettingsRepositoryTest {

    private val dataStore = FakeDataStore(RecapPreferences.getDefaultInstance())

    private val repository = DataStoreSettingsRepository(dataStore)

    @Test
    fun `fresh store reads both default models`() = runTest {
        assertEquals(
            AppSettings(
                transcriptionModel = DefaultModels.TRANSCRIPTION,
                summaryModel = DefaultModels.SUMMARY,
                retryStrategy = RetryStrategy.EXPONENTIAL
            ),
            repository.settings.first(),
        )
    }

    @Test
    fun `saved models are read back`() = runTest {
        repository.setTranscriptionModel("gemini-3.5-flash")
        repository.setSummaryModel("gemini-custom-model")

        assertEquals(
            AppSettings(
                transcriptionModel = "gemini-3.5-flash",
                summaryModel = "gemini-custom-model",
                retryStrategy = RetryStrategy.EXPONENTIAL
            ),
            repository.settings.first(),
        )
    }

    @Test
    fun `saving one model leaves the other model unchanged`() = runTest {
        repository.setSummaryModel("gemini-3.5-flash")

        assertEquals(DefaultModels.TRANSCRIPTION, repository.settings.first().transcriptionModel)

        repository.setTranscriptionModel("gemini-3.8-flash")

        assertEquals("gemini-3.5-flash", repository.settings.first().summaryModel)
    }

    @Test
    fun `saving a model keeps the stored api key`() = runTest {
        val ciphertext = byteArrayOf(1, 2, 3)
        val iv = byteArrayOf(4, 5, 6)
        dataStore.updateData {
            it.copy {
                apiKeyCiphertext = ciphertext.toByteString()
                apiKeyIv = iv.toByteString()
            }
        }

        repository.setTranscriptionModel("gemini-3.5-flash")

        val stored = dataStore.data.first()
        assertContentEquals(ciphertext, stored.apiKeyCiphertext.toByteArray())
        assertContentEquals(iv, stored.apiKeyIv.toByteArray())
    }

    @Test
    fun `setting a retry strategy keeps it`() = runTest {

        // WHEN
        repository.setRetryStrategy(RetryStrategy.FIXED)

        // THEN
        assertEquals(RetryStrategy.FIXED, repository.settings.first().retryStrategy)
    }

    @Test
    fun `retry strategy can be changed`() = runTest {

        // WHEN
        repository.setRetryStrategy(RetryStrategy.EXPONENTIAL)

        repository.setRetryStrategy(RetryStrategy.LINEAR)

        // THEN
        assertEquals(RetryStrategy.LINEAR, repository.settings.first().retryStrategy)
    }

    @Test
    fun `onboarding is not completed on a fresh store and stays completed once set`() = runTest {
        assertEquals(false, repository.onboardingCompleted.first())

        repository.setOnboardingCompleted()

        assertEquals(true, repository.onboardingCompleted.first())
    }

    @Test
    fun `task reminders are on by default and can be switched off`() = runTest {
        assertEquals(true, repository.settings.first().taskRemindersEnabled)

        repository.setTaskRemindersEnabled(false)

        assertEquals(false, repository.settings.first().taskRemindersEnabled)
    }

    @Test
    fun `the theme follows the system on a fresh store and a chosen theme is read back with the other settings kept`() = runTest {
        assertEquals(ThemeMode.SYSTEM, repository.settings.first().themeMode)
        repository.setSummaryModel("gemini-3.5-flash")

        repository.setThemeMode(ThemeMode.DARK)

        assertEquals(ThemeMode.DARK, repository.settings.first().themeMode)
        assertEquals("gemini-3.5-flash", repository.settings.first().summaryModel)
        repository.setThemeMode(ThemeMode.LIGHT)
        assertEquals(ThemeMode.LIGHT, repository.settings.first().themeMode)
        repository.setThemeMode(ThemeMode.SYSTEM)
        assertEquals(ThemeMode.SYSTEM, repository.settings.first().themeMode)
    }

    @Test
    fun `an unknown stored theme number follows the system`() = runTest {
        dataStore.updateData { it.toBuilder().setThemeModeValue(42).build() }

        assertEquals(ThemeMode.SYSTEM, repository.settings.first().themeMode)
    }
}
