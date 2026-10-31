package com.thekalpeshpawar.recap.core.recording

import java.io.File

/**
 * [AudioRecorder] that records how it was called and can be told to fail.
 *
 * @property amplitude value [maxAmplitude] returns, e.g. 16_384 for a half-loud signal.
 * @property startError exception [start] throws instead of starting; null to start normally.
 * @property stopError exception [stop] throws, e.g. the one `MediaRecorder` throws when no audio arrived; null to stop
 * normally.
 * @property startedFiles files passed to [start], in order.
 * @property pauseCount number of [pause] calls.
 * @property resumeCount number of [resume] calls.
 * @property stopCount number of [stop] calls.
 * @property releaseCount number of [release] calls.
 * @property amplitudeReads number of [maxAmplitude] calls, i.e. samples taken.
 */
class FakeAudioRecorder : AudioRecorder {

    var amplitude: Int = 0
    var startError: Exception? = null
    var stopError: RuntimeException? = null

    val startedFiles = mutableListOf<File>()
    var pauseCount = 0
        private set
    var resumeCount = 0
        private set
    var stopCount = 0
        private set
    var releaseCount = 0
        private set
    var amplitudeReads = 0
        private set

    /** Throws [startError] if set; otherwise writes the file, as a real recorder would. */
    override fun start(file: File) {
        startError?.let { throw it }
        startedFiles += file
        file.writeText("audio")
    }

    override fun pause() {
        pauseCount++
    }

    override fun resume() {
        resumeCount++
    }

    /** Throws [stopError] if set. */
    override fun stop() {
        stopCount++
        stopError?.let { throw it }
    }

    override fun release() {
        releaseCount++
    }

    override fun maxAmplitude(): Int {
        amplitudeReads++
        return amplitude
    }
}
