package com.thekalpeshpawar.recap.core.data.repository

import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.RetryStrategy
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
}
