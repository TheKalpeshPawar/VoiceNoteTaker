package com.thekalpeshpawar.recap.core.model

enum class ProcessingStatus {
    RECORDING,
    PENDING,
    PROCESSING,
    READY,
    FAILED
}


object FailureReasons {
    const val RECORDING_INTERRUPTED = "RECORDING_INTERRUPTED"
    const val RECORDING_NOT_SAVED = "RECORDING_NOT_SAVED"
    const val AUDIO_MISSING = "AUDIO_MISSING"
    const val TRANSCRIPT_MISSING = "TRANSCRIPT_MISSING"
    const val NO_API_KEY = "NO_API_KEY"
}
