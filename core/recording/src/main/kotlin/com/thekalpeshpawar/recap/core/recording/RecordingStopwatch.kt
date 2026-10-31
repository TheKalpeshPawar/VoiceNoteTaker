package com.thekalpeshpawar.recap.core.recording

import kotlin.time.ComparableTimeMark
import kotlin.time.Duration
import kotlin.time.TimeSource


class RecordingStopwatch(
    private val timeSource: TimeSource.WithComparableMarks
) {

    /** Time recorded before the current stretch. */
    private var recorded: Duration = Duration.ZERO

    /** Mark taken when the current stretch began; null while not running. */
    private var runningSince: ComparableTimeMark? = null

    /** Starts measuring from zero. */
    fun start() {
        recorded = Duration.ZERO
        runningSince = timeSource.markNow()
    }

    /** Stops measuring and keeps the time recorded so far; does nothing while paused. */
    fun pause() {
        val since = runningSince ?: return
        recorded += since.elapsedNow()
        runningSince = null
    }

    /** Continues measuring after [pause]; does nothing while running. */
    fun resume() {
        if (runningSince == null) {
            runningSince = timeSource.markNow()
        }
    }

    /** Recorded time so far, e.g. 5 seconds after recording 3 s, pausing 5 s and recording 2 s. */
    fun elapsed(): Duration {
        return recorded + (runningSince?.elapsedNow() ?: Duration.ZERO)
    }

}