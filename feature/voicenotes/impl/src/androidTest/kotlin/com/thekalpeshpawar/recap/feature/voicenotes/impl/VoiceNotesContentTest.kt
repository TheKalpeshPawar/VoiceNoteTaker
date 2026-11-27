package com.thekalpeshpawar.recap.feature.voicenotes.impl

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.playback.PlaybackState
import com.thekalpeshpawar.recap.core.recording.RecorderFailure
import com.thekalpeshpawar.recap.core.recording.RecorderState
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class VoiceNotesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sentIntents = mutableListOf<VoiceNotesIntent>()

    private val latestRecording = VoiceNoteCard(
        recordingId = "latest",
        title = "Recording_2026-11-27_10:00:00",
        createdAt = Instant.parse("2026-11-27T10:00:00Z"),
        duration = 12.seconds,
        waveform = emptyList(),
        audioPath = "/data/latest.m4a",
        processingStatus = ProcessingStatus.READY,
        waitingReason = null,
    )

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun setContent(recorder: RecorderState, microphoneDenied: Boolean = false) {
        setContent(VoiceNotesState(recorder = recorder), microphoneDenied)
    }

    private fun setContent(state: VoiceNotesState, microphoneDenied: Boolean = false) {
        composeRule.setContent {
            RecapTheme {
                VoiceNotesContent(
                    state = state,
                    onIntent = { sentIntents += it },
                    microphoneDenied = microphoneDenied,
                )
            }
        }
    }

    @Test
    fun idle_showsReady_andRecordSendsStartRecording() {
        setContent(RecorderState.Idle)

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_ready)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_record)).performClick()

        assertEquals(listOf<VoiceNotesIntent>(VoiceNotesIntent.StartRecording), sentIntents)
    }

    @Test
    fun recording_showsTimeAndLevel_andStopSendsStopRecording() {
        setContent(
            RecorderState.Recording(recordingId = "id", elapsed = 72.seconds, level = 37)
        )

        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_recording, "01:12", 37)
        ).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_stop)).performClick()

        assertEquals(listOf<VoiceNotesIntent>(VoiceNotesIntent.StopRecording), sentIntents)
    }

    @Test
    fun paused_showsFrozenTime_andStop() {
        setContent(RecorderState.Paused(recordingId = "id", elapsed = 5.seconds))

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_paused, "00:05")).assertIsDisplayed()
        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_stop)
        ).assertIsEnabled()
    }

    @Test
    fun saving_disableStop() {
        setContent(RecorderState.Saving(recordingId = "id"))

        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_saving)
        ).assertIsDisplayed()

        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_stop)
        ).assertIsNotEnabled().performClick()

        assertEquals(emptyList(), sentIntents)
    }

    @Test
    fun failed_showsReadableReason_andOffersRecord() {
        setContent(RecorderState.Failed(RecorderFailure.MICROPHONE_BUSY))

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_failed_microphone_busy)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_record)).assertIsEnabled()
    }

    @Test
    fun microphoneDenied_showsMessage() {
        setContent(RecorderState.Idle, microphoneDenied = true)

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_microphone_denied)).assertIsDisplayed()
    }

    @Test
    fun noRecording_showsNoPlayPauseButton() {
        setContent(RecorderState.Idle)

        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_play_latest)
        ).assertDoesNotExist()

        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_pause)
        ).assertDoesNotExist()
    }

    @Test
    fun recordingSaved_showsPlayLatestAndItsLength_andPlaySendsPlayLatest() {
        setContent(VoiceNotesState(latestRecording = latestRecording))

        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_playback_time, "00:00", "00:12")
        ).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_play_latest)).performClick()

        assertEquals(listOf<VoiceNotesIntent>(VoiceNotesIntent.PlayLatest), sentIntents)
    }

    @Test
    fun latestPlaying_showsPositionAndPause_andPauseSendsPausePlayback() {
        setContent(
            VoiceNotesState(
                latestRecording = latestRecording,
                playbackState = PlaybackState(
                    recordingId = "latest",
                    isPlaying = true,
                    position = 5.seconds,
                    duration = 12.seconds,
                ),
            )
        )

        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_playback_time, "00:05", "00:12")
        ).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_pause)).performClick()

        assertEquals(listOf<VoiceNotesIntent>(VoiceNotesIntent.PausePlayback), sentIntents)
    }

    @Test
    fun anotherRecordingPlaying_latestStillShowsPlayLatestFromZero() {
        setContent(
            VoiceNotesState(
                latestRecording = latestRecording,
                playbackState = PlaybackState(recordingId = "older", isPlaying = true, position = 5.seconds),
            )
        )

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_play_latest)).assertIsDisplayed()
        composeRule.onNodeWithText(
            string(R.string.feature_voicenotes_impl_playback_time, "00:00", "00:12")
        ).assertIsDisplayed()
    }
}
