package com.thekalpeshpawar.recap.feature.settings.impl

import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.ThemeMode
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus

/** A dialog shown over the settings screen. */
enum class SettingsDialog { KeyEntry, ConfirmRemove, Retries }

/** Which default model a model picker changes. */
enum class ModelPurpose { Transcription, Summary }

/**
 * UI state of the settings screen.
 *
 * @property keyState the stored key, masked; null until it has been read.
 * @property settings the saved settings; null until they have been read.
 * @property dialog the open dialog; null when none.
 * @property picker the default model being picked; null when no picker is open.
 * @property entryStatus what the key dialog says about the key being saved.
 * @property savedUnchecked true after a key was saved offline, until the key dialog opens again.
 * @property notificationsBlocked true when the phone does not let Recap post notifications.
 */
data class SettingsState(
    val keyState: ApiKeyState? = null,
    val settings: AppSettings? = null,
    val dialog: SettingsDialog? = null,
    val picker: ModelPurpose? = null,
    val entryStatus: KeyFieldStatus = KeyFieldStatus.NONE,
    val savedUnchecked: Boolean = false,
    val notificationsBlocked: Boolean = false,
)

/** Actions the settings screen sends to [SettingsViewModel]. */
sealed interface SettingsIntent {
    /** Add or Replace was tapped. */
    data object OpenKeyEntry : SettingsIntent

    /** Save was tapped in the key dialog with [key]. */
    data class SaveKey(val key: String) : SettingsIntent

    /** Remove was tapped. */
    data object OpenRemove : SettingsIntent

    /** Removing the key was confirmed. */
    data object ConfirmRemove : SettingsIntent

    /** The open dialog was dismissed. */
    data object DismissDialog : SettingsIntent

    /** Get a free key was tapped. */
    data object OpenAiStudio : SettingsIntent

    /** A model row was tapped. */
    data class OpenPicker(val purpose: ModelPurpose) : SettingsIntent

    /** [model] was chosen in the open model picker. */
    data class PickModel(val model: String) : SettingsIntent

    /** The model picker was closed without a choice. */
    data object ClosePicker : SettingsIntent

    /** The Task reminders switch was set to [enabled]. */
    data class SetTaskReminders(val enabled: Boolean) : SettingsIntent

    /** The screen read whether the phone allows Recap's notifications. */
    data class NotificationsChecked(val enabled: Boolean) : SettingsIntent

    /** Open settings was tapped on the blocked notifications note. */
    data object OpenNotificationSettings : SettingsIntent

    /** The Retries row was tapped. */
    data object OpenRetries : SettingsIntent

    /** [strategy] was chosen in the Retries dialog. */
    data class PickRetryStrategy(val strategy: RetryStrategy) : SettingsIntent

    /** [mode] was chosen in the Theme buttons. */
    data class PickTheme(val mode: ThemeMode) : SettingsIntent
}

/** One-off events from [SettingsViewModel]. */
sealed interface SettingsEffect {
    /** Open [url] in the browser. */
    data class OpenUrl(val url: String) : SettingsEffect

    /** Open the phone's notification settings for Recap. */
    data object OpenNotificationSettings : SettingsEffect

    /** A setting could not be saved. */
    data object SaveFailed : SettingsEffect
}
