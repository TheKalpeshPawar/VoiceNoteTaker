package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Reads and writes the user's settings.
 */
interface SettingsRepository {

    /** The current settings; a model the user has not chosen is its default. */
    val settings: Flow<AppSettings>

    /** Saves [model] as the default transcription model. */
    suspend fun setTranscriptionModel(model: String)

    /** Saves [model] as the default summary model. */
    suspend fun setSummaryModel(model: String)

    suspend fun setRetryStrategy(strategy: RetryStrategy)

    /** Whether onboarding was finished or skipped; false on a fresh install. */
    val onboardingCompleted: Flow<Boolean>

    /** Records that onboarding was finished or skipped, so it is not shown again. */
    suspend fun setOnboardingCompleted()

    /** Switches the daily task reminder on or off. */
    suspend fun setTaskRemindersEnabled(enabled: Boolean)

    /** Saves the colour scheme choice. */
    suspend fun setThemeMode(mode: ThemeMode)
}
