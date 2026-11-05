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
import com.thekalpeshpawar.recap.core.recording.RecorderFailure
import com.thekalpeshpawar.recap.core.recording.RecorderState
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class VoiceNotesContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sentIntents = mutableListOf<VoiceNotesIntent>()

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun setContent(recorder: RecorderState, microphoneDenied: Boolean = false) {
        composeRule.setContent {
            RecapTheme {
                VoiceNotesContent(
                    state = VoiceNotesState(recorder = recorder),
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
}
