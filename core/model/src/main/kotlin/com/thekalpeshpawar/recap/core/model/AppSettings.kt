package com.thekalpeshpawar.recap.core.model

/**
 * The user's settings.
 *
 * @property transcriptionModel Gemini model id for new recordings, for example "gemini-3.5-flash-lite".
 * @property summaryModel Gemini model id for regenerated summaries and action items, for example "gemini-3.8-flash".
 * @property retryStrategy how failed Gemini requests are retried.
 * @property taskRemindersEnabled whether the daily reminder for tasks due today is posted.
 * @property themeMode the chosen colour scheme.
 */
data class AppSettings(
    val transcriptionModel: String,
    val summaryModel: String,
    val retryStrategy: RetryStrategy = RetryStrategy.EXPONENTIAL,
    val taskRemindersEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)
