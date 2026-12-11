package com.thekalpeshpawar.recap.core.designsystem.component

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * [Waveform] that seeks: a tap or a horizontal drag reports the touched share of its width to [onSeek].
 *
 * @param onSeek called with the target share from 0 to 1, e.g. 0.25 for a tap a quarter of the way in.
 */
@Composable
fun SeekableWaveform(
    levels: List<Int>,
    progress: Float,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentOnSeek by rememberUpdatedState(onSeek)
    Waveform(
        levels = levels,
        progress = progress,
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset -> currentOnSeek((offset.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    currentOnSeek((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    )
}
