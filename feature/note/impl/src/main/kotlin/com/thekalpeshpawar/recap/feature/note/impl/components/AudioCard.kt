package com.thekalpeshpawar.recap.feature.note.impl.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.recap.core.designsystem.component.SeekableWaveform
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.playback.PlaybackState
import com.thekalpeshpawar.recap.feature.note.impl.R
import kotlin.time.Duration

/** The note's player: play or pause, the seekable waveform and elapsed and total time; a message card when the audio is gone. */
@Composable
internal fun AudioCard(
    note: VoiceNote,
    audioState: AudioState,
    playback: PlaybackState,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isLoaded = playback.recordingId == note.recordingId
    val isPlaying = isLoaded && playback.isPlaying
    val total = playback.duration?.takeIf { isLoaded } ?: note.duration
    val position = if (isLoaded) playback.position else Duration.ZERO
    val progress = if (total.isPositive()) (position / total).toFloat() else 0f

    if (audioState == AudioState.Missing) {
        MessageCard(
            text = stringResource(R.string.feature_note_impl_audio_missing),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            icon = Icons.AutoMirrored.Filled.VolumeOff,
            modifier = modifier,
        )
        return
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FilledIconButton(onClick = onTogglePlay, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.feature_note_impl_pause else R.string.feature_note_impl_play,
                    ),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                val positionText = stringResource(R.string.feature_note_impl_position, position.toClock(), total.toClock())
                SeekableWaveform(
                    levels = note.waveform,
                    progress = progress,
                    onSeek = onSeek,
                    label = stringResource(R.string.feature_note_impl_playback_position),
                    positionText = positionText,
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                )
                Text(
                    text = positionText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** This duration as minutes and two-digit seconds, e.g. "8:14". */
internal fun Duration.toClock(): String = toComponents { minutes, seconds, _ ->
    "$minutes:${seconds.toString().padStart(2, '0')}"
}
