package com.thekalpeshpawar.recap.core.model

import kotlin.time.Duration
import kotlin.time.Instant


data class VoiceNoteCard(
    val recordingId: String,
    val title: String,
    val createdAt: Instant,
    val duration: Duration,
    val waveform: List<Int>,
    val audioPath: String?,
    val processingStatus: ProcessingStatus,
    val waitingReason: WaitingReason?,
)