package com.thekalpeshpawar.recap.core.designsystem.component

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription

/**
 * [Waveform] that seeks: a tap or a horizontal drag reports the touched share of its width to [onSeek].
 * Accessibility services see it as an adjustable progress bar named [label] whose value reads as [positionText].
 *
 * @param onSeek called with the target share from 0 to 1, e.g. 0.25 for a tap a quarter of the way in.
 * @param label what the bar is, e.g. "Playback position".
 * @param positionText the position in words or clock form, e.g. "1:12 / 3:27".
 */
@Composable
fun SeekableWaveform(
    levels: List<Int>,
    progress: Float,
    onSeek: (Float) -> Unit,
    label: String,
    positionText: String,
    modifier: Modifier = Modifier,
) {
    val currentOnSeek by rememberUpdatedState(onSeek)
    Waveform(
        levels = levels,
        progress = progress,
        modifier = modifier
            .semantics {
                contentDescription = label
                stateDescription = positionText
                progressBarRangeInfo = ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                setProgress { target ->
                    currentOnSeek(target.coerceIn(0f, 1f))
                    true
                }
            }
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
