package com.thekalpeshpawar.recap.feature.settings.impl

import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus

/** A dialog shown over the settings screen. */
enum class SettingsDialog { KeyEntry, ConfirmRemove }

/**
 * UI state of the settings screen.
 *
 * @property keyState the stored key, masked; null until it has been read.
 * @property dialog the open dialog; null when none.
 * @property entryStatus what the key dialog says about the key being saved.
 * @property savedUnchecked true after a key was saved offline, until the key dialog opens again.
 */
data class SettingsState(
    val keyState: ApiKeyState? = null,
    val dialog: SettingsDialog? = null,
    val entryStatus: KeyFieldStatus = KeyFieldStatus.NONE,
    val savedUnchecked: Boolean = false,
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
}

/** One-off events from [SettingsViewModel]. */
sealed interface SettingsEffect {
    /** Open [url] in the browser. */
    data class OpenUrl(val url: String) : SettingsEffect
}
