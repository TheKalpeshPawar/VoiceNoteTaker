package com.thekalpeshpawar.recap.feature.voicenotes.impl

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.recording.RecorderFailure
import com.thekalpeshpawar.recap.core.recording.RecorderState
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** Main screen; for now shows the recorder state with one Record / Stop button. */
@Composable
internal fun VoiceNotesScreen(
    modifier: Modifier = Modifier,
    viewModel: VoiceNotesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var microphoneDenied by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        if (results[Manifest.permission.RECORD_AUDIO] == true) {
            viewModel.onIntent(VoiceNotesIntent.StartRecording)
        } else {
            microphoneDenied = true
        }
    }

    VoiceNotesContent(
        state = state,
        onIntent = { intent ->
            when (intent) {
                VoiceNotesIntent.StartRecording -> {
                    microphoneDenied = false
                    if (
                        context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        viewModel.onIntent(intent)
                    } else {
                        permissionLauncher.launch(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                arrayOf(Manifest.permission.RECORD_AUDIO)
                            }
                        )
                    }
                }

                else -> viewModel.onIntent(intent)
            }
        },
        modifier = modifier,
        microphoneDenied = microphoneDenied,
    )
}

/** Stateless content of [VoiceNotesScreen]: the recorder state as text and the button for it. */
@Composable
internal fun VoiceNotesContent(
    state: VoiceNotesState,
    onIntent: (VoiceNotesIntent) -> Unit,
    modifier: Modifier = Modifier,
    microphoneDenied: Boolean = false,
) {
    val recorderState = state.recorder

    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = recorderState.statusText(),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )

            when (recorderState) {
                RecorderState.Idle, is RecorderState.Failed -> Button(
                    onClick = { onIntent(VoiceNotesIntent.StartRecording) },
                ) {
                    Text(text = stringResource(R.string.feature_voicenotes_impl_record))
                }

                is RecorderState.Recording, is RecorderState.Paused -> Button(
                    onClick = { onIntent(VoiceNotesIntent.StopRecording) },
                ) {
                    Text(text = stringResource(R.string.feature_voicenotes_impl_stop))
                }

                is RecorderState.Saving -> Button(
                    onClick = { onIntent(VoiceNotesIntent.StopRecording) },
                    enabled = false,
                ) {
                    Text(text = stringResource(R.string.feature_voicenotes_impl_stop))
                }
            }

            state.latestRecording?.let { latest ->
                val playback = state.playbackState
                val isLatestLoaded = playback.recordingId == latest.recordingId
                val isPlaying = playback.isPlaying && isLatestLoaded

                Button(
                    onClick = {
                        onIntent(
                            if (isPlaying) VoiceNotesIntent.PausePlayback else VoiceNotesIntent.PlayLatest,
                        )
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (isPlaying) {
                                R.string.feature_voicenotes_impl_pause
                            } else {
                                R.string.feature_voicenotes_impl_play_latest
                            },
                        ),
                    )
                }

                Text(
                    text = stringResource(
                        R.string.feature_voicenotes_impl_playback_time,
                        (if (isLatestLoaded) playback.position else Duration.ZERO).toTimerText(),
                        (playback.duration.takeIf { isLatestLoaded } ?: latest.duration).toTimerText(),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            if (microphoneDenied) {
                Text(
                    text = stringResource(R.string.feature_voicenotes_impl_microphone_denied),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** Status line for this state, e.g. "Recording 00:12 · level 37". */
@Composable
private fun RecorderState.statusText(): String = when (this) {
    RecorderState.Idle -> stringResource(R.string.feature_voicenotes_impl_ready)
    is RecorderState.Recording -> stringResource(
        R.string.feature_voicenotes_impl_recording,
        elapsed.toTimerText(),
        level,
    )
    is RecorderState.Paused -> stringResource(R.string.feature_voicenotes_impl_paused, elapsed.toTimerText())
    is RecorderState.Saving -> stringResource(R.string.feature_voicenotes_impl_saving)
    is RecorderState.Failed -> stringResource(reason.messageRes())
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

@Preview
@Composable
private fun VoiceNotesContentIdlePreview() {
    RecapTheme {
        VoiceNotesContent(
            state = VoiceNotesState(recorder = RecorderState.Idle),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun VoiceNotesContentRecordingPreview() {
    RecapTheme {
        VoiceNotesContent(
            state = VoiceNotesState(
                recorder = RecorderState.Recording(recordingId = "preview", elapsed = 12.seconds, level = 37),
            ),
            onIntent = {},
        )
    }
}

@Preview
@Composable
private fun VoiceNotesContentMicrophoneDeniedPreview() {
    RecapTheme {
        VoiceNotesContent(
            state = VoiceNotesState(recorder = RecorderState.Idle),
            onIntent = {},
            microphoneDenied = true,
        )
    }
}
