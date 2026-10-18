package com.thekalpeshpawar.recap.core.database.model

import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason


class VoiceNoteCardRow(
    val recordingId: String,
    val title: String,
    val createdAt: Long,
    val durationMs: Long,
    val waveform: ByteArray?,
    val audioPath: String?,
    val processingStatus: ProcessingStatus,
    val waitingReason: WaitingReason?,
)