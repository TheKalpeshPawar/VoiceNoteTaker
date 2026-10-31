package com.thekalpeshpawar.recap.core.recording

/** Largest value `MediaRecorder.getMaxAmplitude()` reports for 16-bit audio. */
private const val MAX_AMPLITUDE = 32_767

/** Level of the loudest bar in a waveform. */
private const val MAX_LEVEL = 100

/**
 * Reduces amplitude samples to [count] waveform levels from 0 to 100.
 *
 * Each level is the loudest sample of its group of consecutive samples; with fewer samples than [count], samples
 * repeat, and with none, every level is 0. For example, 6,400 samples become 64 levels of 100 samples each.
 */
fun List<Int>.toWaveformLevels(count: Int = 64): List<Int> {
    if (isEmpty()) return List(count) { 0 }

    return List(count) { index ->
        val start = index * size / count
        val end = maxOf(start + 1, (index + 1) * size / count)
        subList(start, end).max().amplitudeToLevel()
    }
}

/** Scales an amplitude from 0 to [MAX_AMPLITUDE] to a level from 0 to [MAX_LEVEL]. */
internal fun Int.amplitudeToLevel(): Int =
    (toLong() * MAX_LEVEL / MAX_AMPLITUDE).coerceIn(0, MAX_LEVEL.toLong()).toInt()
