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
}