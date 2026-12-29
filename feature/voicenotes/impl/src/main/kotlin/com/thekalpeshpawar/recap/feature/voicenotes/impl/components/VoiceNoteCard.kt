package com.thekalpeshpawar.recap.feature.voicenotes.impl.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.recap.core.designsystem.component.Waveform
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.playback.PlaybackState
import com.thekalpeshpawar.recap.feature.voicenotes.impl.CardChip
import com.thekalpeshpawar.recap.feature.voicenotes.impl.R
import com.thekalpeshpawar.recap.feature.voicenotes.impl.VoiceNoteItem
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** One recording on the Voice notes tab: title, time and duration, chip, player and the button that opens the note. */
@Composable
internal fun VoiceNoteCard(
    item: VoiceNoteItem,
    playback: PlaybackState,
    onTogglePlay: () -> Unit,
    onOpenNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val card = item.card
    val isLoaded = playback.recordingId == card.recordingId
    val isPlaying = isLoaded && playback.isPlaying
    val total = playback.duration?.takeIf { isLoaded } ?: card.duration
    val progress = if (isLoaded && total.isPositive()) (playback.position / total).toFloat() else 0f

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(
                            R.string.feature_voicenotes_impl_time_and_duration,
                            card.createdAt.toClockTime(),
                            card.duration.toCardDuration(),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StatusChip(item.chip)
                }
            }
            if (item.audioState == AudioState.Available) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FilledIconButton(onClick = onTogglePlay, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) {
                                    R.string.feature_voicenotes_impl_pause
                                } else {
                                    R.string.feature_voicenotes_impl_play
                                },
                            ),
                        )
                    }
                    Waveform(
                        levels = card.waveform,
                        progress = progress,
                        modifier = Modifier.weight(1f).height(40.dp),
                    )
                }
            } else {
                AudioMissingRow()
            }
            FilledTonalButton(
                onClick = onOpenNote,
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            ) {
                Text(
                    text = stringResource(R.string.feature_voicenotes_impl_read_note),
                    modifier = Modifier.weight(1f),
                )
                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun StatusChip(chip: CardChip) {
    val (label, icon) = when (chip) {
        CardChip.None -> return
        CardChip.NoApiKey -> R.string.feature_voicenotes_impl_chip_no_api_key to Icons.Filled.Key
        CardChip.WaitingForNetwork ->
            R.string.feature_voicenotes_impl_chip_waiting_for_network to Icons.Filled.WifiOff
    }
    val contentColor = if (chip == CardChip.NoApiKey) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.outline
    }
    val text = stringResource(label)
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(text) },
        modifier = Modifier.clearAndSetSemantics { contentDescription = text },
        leadingIcon = {
            Icon(icon, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize))
        },
        colors = AssistChipDefaults.assistChipColors(
            disabledLabelColor = contentColor,
            disabledLeadingIconContentColor = contentColor,
        ),
    )
}

@Composable
private fun AudioMissingRow() {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.feature_voicenotes_impl_audio_missing),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** This instant as a local 24-hour clock time, e.g. "10:42". */
private fun kotlin.time.Instant.toClockTime(): String =
    Instant.ofEpochMilli(toEpochMilliseconds())
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))

/** This duration as minutes and two-digit seconds, e.g. "8:14". */
private fun Duration.toCardDuration(): String = toComponents { minutes, seconds, _ ->
    "$minutes:${seconds.toString().padStart(2, '0')}"
}

private val previewCard = VoiceNoteCard(
    recordingId = "preview",
    title = "Sprint planning sync",
    createdAt = kotlin.time.Instant.parse("2026-11-27T05:12:00Z"),
    duration = 494.seconds,
    waveform = List(64) { index -> 20 + (index * 37) % 80 },
    audioPath = "/data/preview.m4a",
    processingStatus = ProcessingStatus.PENDING,
    waitingReason = null,
)

@Preview
@Composable
private fun VoiceNoteCardPlayingPreview() {
    RecapTheme {
        VoiceNoteCard(
            item = VoiceNoteItem(previewCard, CardChip.None, AudioState.Available),
            playback = PlaybackState(recordingId = "preview", isPlaying = true, position = 198.seconds),
            onTogglePlay = {},
            onOpenNote = {},
        )
    }
}

@Preview
@Composable
private fun VoiceNoteCardWaitingForNetworkPreview() {
    RecapTheme {
        VoiceNoteCard(
            item = VoiceNoteItem(previewCard, CardChip.WaitingForNetwork, AudioState.Available),
            playback = PlaybackState(),
            onTogglePlay = {},
            onOpenNote = {},
        )
    }
}

@Preview
@Composable
private fun VoiceNoteCardAudioMissingPreview() {
    RecapTheme {
        VoiceNoteCard(
            item = VoiceNoteItem(previewCard, CardChip.NoApiKey, AudioState.Missing),
            playback = PlaybackState(),
            onTogglePlay = {},
            onOpenNote = {},
        )
    }
}
