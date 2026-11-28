package com.thekalpeshpawar.recap.core.data

/**
 * Gemini model ids used when the user has not chosen a model.
 */
object DefaultModels {

    /** Model for new recordings and regenerated transcriptions. */
    const val TRANSCRIPTION = "gemini-3.5-flash-lite"

    /** Model for regenerated summaries and action items. */
    const val SUMMARY = "gemini-3.8-flash"

    /** Models offered by every model picker, in display order. */
    val VERIFIED = listOf(TRANSCRIPTION, "gemini-3.5-flash", SUMMARY)
}
