package com.thekalpeshpawar.recap.core.recording

import org.junit.Test
import kotlin.test.assertEquals

class WaveformLevelsTest {

    @Test
    fun `each level is the loudest sample of its group`() {
        val samples = MutableList(6_400) { 1_000 }
        samples[150] = 32_767

        val levels = samples.toWaveformLevels()

        assertEquals(64, levels.size)
        assertEquals(100, levels[1])
        assertEquals(List(63) { 3 }, levels.filterIndexed { index, _ -> index != 1 })
    }

    @Test
    fun `fewer samples than levels are repeated to fill every level`() {
        val samples = List(10) { index -> index * 3_000 }

        val levels = samples.toWaveformLevels()

        assertEquals(64, levels.size)
        assertEquals(samples.map { it * 100 / 32_767 }, levels.distinct())
    }

    @Test
    fun `no samples give flat zero levels`() {
        assertEquals(List(64) { 0 }, emptyList<Int>().toWaveformLevels())
    }

    @Test
    fun `amplitudes are scaled to 0 to 100 and clamped`() {
        assertEquals(listOf(0, 50, 100, 100, 0), listOf(0, 16_384, 32_767, 40_000, -5).toWaveformLevels(count = 5))
    }

    @Test
    fun `every sample count gives the requested number of levels`() {
        listOf(1, 63, 64, 65, 6_001, 6_400).forEach { sampleCount ->
            assertEquals(64, List(sampleCount) { 1_000 }.toWaveformLevels().size, "for $sampleCount samples")
        }
    }
}
