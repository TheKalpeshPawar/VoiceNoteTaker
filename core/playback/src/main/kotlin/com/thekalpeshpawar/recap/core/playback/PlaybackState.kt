package com.thekalpeshpawar.recap.core.playback

import kotlin.time.Duration

data class PlaybackState(
    val recordingId: String? = null,
    val isPlaying: Boolean = false,
    val position: Duration = Duration.ZERO,
    val duration: Duration? = null
)

