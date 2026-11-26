package com.thekalpeshpawar.recap.core.model

/**
 * The user's settings.
 *
 * @property transcriptionModel Gemini model id for new recordings, for example "gemini-3.5-flash-lite".
 * @property summaryModel Gemini model id for regenerated summaries and action items, for example "gemini-3.8-flash".
 */
data class AppSettings(
    val transcriptionModel: String,
    val summaryModel: String,
    val retryStrategy: RetryStrategy = RetryStrategy.EXPONENTIAL
)
