package com.thekalpeshpawar.recap.feature.voicenotes.impl.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.recap.core.designsystem.component.Waveform
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.recording.RecorderFailure
import com.thekalpeshpawar.recap.core.recording.RecorderState
import com.thekalpeshpawar.recap.feature.voicenotes.impl.R
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The record card docked at the bottom of the main screen, drawn for each recorder state. */
@Composable
internal fun RecordCard(
    recorder: RecorderState,
    recordModel: String,
    microphoneDenied: Boolean,
    onPickModel: () -> Unit,
    onRecord: () -> Unit,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        shadowElevation = 6.dp,
    ) {
        Box(modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 20.dp)) {
            when (recorder) {
                RecorderState.Idle, is RecorderState.Failed -> IdleContent(
                    recordModel = recordModel,
                    message = when {
                        microphoneDenied -> R.string.feature_voicenotes_impl_microphone_denied
                        recorder is RecorderState.Failed -> recorder.reason.messageRes()
                        else -> null
                    },
                    showOpenSettings = microphoneDenied,
                    onPickModel = onPickModel,
                    onRecord = onRecord,
                    onOpenAppSettings = onOpenAppSettings,
                )

                is RecorderState.Recording -> ActiveContent(
                    elapsed = recorder.elapsed,
                    level = recorder.level,
                    isPaused = false,
                    onPauseResume = onPauseResume,
                    onStop = onStop,
                )

                is RecorderState.Paused -> ActiveContent(
                    elapsed = recorder.elapsed,
                    level = 0,
                    isPaused = true,
                    onPauseResume = onPauseResume,
                    onStop = onStop,
                )

                is RecorderState.Saving -> Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.feature_voicenotes_impl_saving),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun IdleContent(
    recordModel: String,
    @StringRes message: Int?,
    showOpenSettings: Boolean,
    onPickModel: () -> Unit,
    onRecord: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (message != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                if (showOpenSettings) {
                    TextButton(onClick = onOpenAppSettings) {
                        Text(stringResource(R.string.feature_voicenotes_impl_open_settings))
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val modelLabel = stringResource(R.string.feature_voicenotes_impl_record_model_label, recordModel)
            AssistChip(
                onClick = onPickModel,
                label = { Text(text = recordModel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 16.dp)
                    .semantics { contentDescription = modelLabel },
            )
            Button(onClick = onRecord, modifier = Modifier.height(56.dp)) {
                Icon(Icons.Filled.Mic, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.feature_voicenotes_impl_record),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun ActiveContent(
    elapsed: Duration,
    level: Int,
    isPaused: Boolean,
    onPauseResume: () -> Unit,
    onStop: () -> Unit,
) {
    val recentLevels = remember { mutableStateListOf<Int>() }
    LaunchedEffect(level, isPaused) {
        if (!isPaused) {
            recentLevels.add(level)
            if (recentLevels.size > LEVEL_BARS) recentLevels.removeAt(0)
        }
    }
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier.semantics(mergeDescendants = true) {},
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!isPaused) PulsingDot()
                Text(
                    text = stringResource(
                        if (isPaused) {
                            R.string.feature_voicenotes_impl_paused_label
                        } else {
                            R.string.feature_voicenotes_impl_recording_label
                        },
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Text(
                text = elapsed.toTimerText(),
                style = MaterialTheme.typography.headlineLarge.copy(fontFeatureSettings = "tnum"),
            )
        }
        Waveform(
            levels = recentLevels.toList(),
            progress = 1f,
            modifier = Modifier.width(160.dp).height(32.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            FilledTonalIconButton(onClick = onPauseResume, modifier = Modifier.size(56.dp)) {
                Icon(
                    imageVector = if (isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = stringResource(
                        if (isPaused) R.string.feature_voicenotes_impl_resume else R.string.feature_voicenotes_impl_pause,
                    ),
                )
            }
            FilledIconButton(onClick = onStop, modifier = Modifier.size(72.dp)) {
                Icon(Icons.Filled.Stop, contentDescription = stringResource(R.string.feature_voicenotes_impl_stop))
            }
        }
    }
}

@Composable
private fun PulsingDot() {
    val transition = rememberInfiniteTransition(label = "recording dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 800), RepeatMode.Reverse),
        label = "recording dot alpha",
    )
    Box(
        modifier = Modifier
            .size(10.dp)
            .alpha(alpha)
            .background(MaterialTheme.colorScheme.error, CircleShape),
    )
}

/** Message shown for this failure, e.g. "The microphone is in use by another app." */
@StringRes
private fun RecorderFailure.messageRes(): Int = when (this) {
    RecorderFailure.MICROPHONE_BUSY -> R.string.feature_voicenotes_impl_failed_microphone_busy
    RecorderFailure.STORAGE_FULL -> R.string.feature_voicenotes_impl_failed_storage_full
    RecorderFailure.TOO_SHORT -> R.string.feature_voicenotes_impl_failed_too_short
}

/** This duration as minutes and seconds, e.g. "03:07". */
private fun Duration.toTimerText(): String = toComponents { minutes, seconds, _ ->
    "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}

private const val LEVEL_BARS = 16

@Preview
@Composable
private fun RecordCardIdlePreview() {
    RecapTheme {
        RecordCard(RecorderState.Idle, "gemini-3.5-flash-lite", false, {}, {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun RecordCardRecordingPreview() {
    RecapTheme {
        RecordCard(RecorderState.Recording("preview", 192.seconds, 40), "gemini-3.5-flash-lite", false, {}, {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun RecordCardPausedPreview() {
    RecapTheme {
        RecordCard(RecorderState.Paused("preview", 192.seconds), "gemini-3.5-flash-lite", false, {}, {}, {}, {}, {})
    }
}

@Preview
@Composable
private fun RecordCardPermissionDeniedPreview() {
    RecapTheme {
        RecordCard(RecorderState.Idle, "gemini-3.5-flash-lite", true, {}, {}, {}, {}, {})
    }
}
