package com.thekalpeshpawar.recap.feature.onboarding.impl

import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus

/** Which model the open picker chooses. */
enum class ModelPurpose { Transcription, Summary }

/**
 * UI state of the onboarding screen.
 *
 * @property key the key typed or pasted so far.
 * @property keyStatus what the line under the key field says.
 * @property transcriptionModel model for new recordings, e.g. "gemini-3.5-flash-lite".
 * @property summaryModel model for regenerated summaries and action items, e.g. "gemini-3.8-flash".
 * @property picker the model the open picker chooses; null when closed.
 */
data class OnboardingState(
    val key: String = "",
    val keyStatus: KeyFieldStatus = KeyFieldStatus.NONE,
    val transcriptionModel: String = "",
    val summaryModel: String = "",
    val picker: ModelPurpose? = null,
)

/** Actions the onboarding screen sends to [OnboardingViewModel]. */
sealed interface OnboardingIntent {
    /** The key field changed to [key]. */
    data class KeyChanged(val key: String) : OnboardingIntent

    /** Check was tapped. */
    data object CheckKey : OnboardingIntent

    /** A model row was tapped. */
    data class OpenPicker(val purpose: ModelPurpose) : OnboardingIntent

    /** [model] was picked in the open picker. */
    data class PickModel(val model: String) : OnboardingIntent

    /** The picker was closed without a choice. */
    data object ClosePicker : OnboardingIntent

    /** Get a free key was tapped. */
    data object OpenAiStudio : OnboardingIntent

    /** Skip was tapped. */
    data object Skip : OnboardingIntent

    /** Done was tapped. */
    data object Done : OnboardingIntent
}

/** One-off events from [OnboardingViewModel]. */
sealed interface OnboardingEffect {
    /** Onboarding is over; open the main screen. */
    data object Finished : OnboardingEffect

    /** Open [url] in the browser. */
    data class OpenUrl(val url: String) : OnboardingEffect
}
