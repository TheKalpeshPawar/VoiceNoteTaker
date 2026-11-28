package com.thekalpeshpawar.recap.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme

/**
 * Volume levels drawn as rounded vertical bars; bars before [progress] use [playedColor].
 *
 * @param levels volume levels from 0 to 100, e.g. the 64 stored with a recording; empty draws a flat bar.
 * @param progress played share from 0 to 1, e.g. 0.4 when 40 % has played.
 */
@Composable
fun Waveform(
    levels: List<Int>,
    progress: Float,
    modifier: Modifier = Modifier,
    playedColor: Color = MaterialTheme.colorScheme.primary,
    restColor: Color = MaterialTheme.colorScheme.outlineVariant,
) {
    Canvas(modifier = modifier) {
        val barWidth = 3.dp.toPx()
        val gap = 2.dp.toPx()
        if (levels.isEmpty()) {
            drawRoundRect(
                color = restColor,
                topLeft = Offset(0f, (size.height - barWidth) / 2),
                size = Size(size.width, barWidth),
                cornerRadius = CornerRadius(barWidth / 2),
            )
            return@Canvas
        }
        val slot = size.width / levels.size
        val width = minOf(barWidth, slot - gap).coerceAtLeast(1f)
        levels.forEachIndexed { index, level ->
            val height = maxOf(width, size.height * level.coerceIn(0, 100) / 100f)
            val played = (index + 0.5f) / levels.size <= progress
            drawRoundRect(
                color = if (played) playedColor else restColor,
                topLeft = Offset(index * slot + (slot - width) / 2, (size.height - height) / 2),
                size = Size(width, height),
                cornerRadius = CornerRadius(width / 2),
            )
        }
    }
}

@Preview
@Composable
private fun WaveformPreview() {
    RecapTheme {
        Waveform(
            levels = List(64) { index -> 20 + (index * 37) % 80 },
            progress = 0.4f,
            modifier = Modifier.fillMaxWidth().height(40.dp),
        )
    }
}

@Preview
@Composable
private fun WaveformWithoutLevelsPreview() {
    RecapTheme {
        Waveform(levels = emptyList(), progress = 0f, modifier = Modifier.fillMaxWidth().height(40.dp))
    }
}
