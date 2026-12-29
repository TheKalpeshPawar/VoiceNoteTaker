package com.thekalpeshpawar.recap.feature.voicenotes.impl

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.recording.RecorderState
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class VoiceNotesContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun enableAccessibilityChecks() = composeRule.enableAccessibilityChecks()

    private val sentIntents = mutableListOf<VoiceNotesIntent>()

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private val card = VoiceNoteCard(
        recordingId = "a",
        title = "Sprint planning sync",
        createdAt = Instant.parse("2026-11-28T05:12:00Z"),
        duration = 494.seconds,
        waveform = List(64) { 50 },
        audioPath = "/data/a.m4a",
        processingStatus = ProcessingStatus.PENDING,
        waitingReason = null,
    )

    private fun loaded(chip: CardChip = CardChip.None, audioState: AudioState = AudioState.Available) =
        VoiceNotesState(
            isLoading = false,
            groups = listOf(VoiceNoteGroup(DateHeader.Today, listOf(VoiceNoteItem(card, chip, audioState)))),
            recordModel = "gemini-3.5-flash-lite",
        )

    private fun setContent(state: VoiceNotesState) {
        composeRule.setContent {
            RecapTheme {
                VoiceNotesContent(state = state, onIntent = { sentIntents += it })
            }
        }
    }

    @Test
    fun noRecordings_showsEmptyState() {
        setContent(VoiceNotesState(isLoading = false))

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_empty)).assertIsDisplayed()
    }

    @Test
    fun card_showsHeaderTitleAndChip_andOpensItsNote() {
        setContent(loaded(chip = CardChip.WaitingForNetwork))

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_today)).assertIsDisplayed()
        composeRule.onNodeWithText("Sprint planning sync").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.feature_voicenotes_impl_chip_waiting_for_network))
            .assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_read_note)).performClick()

        assertEquals(listOf<VoiceNotesIntent>(VoiceNotesIntent.OpenNote("a")), sentIntents)
    }

    @Test
    fun cardPlay_sendsTogglePlayForThatCard() {
        setContent(loaded())

        composeRule.onNodeWithContentDescription(string(R.string.feature_voicenotes_impl_play)).performClick()

        assertEquals(listOf<VoiceNotesIntent>(VoiceNotesIntent.TogglePlay("a")), sentIntents)
    }

    @Test
    fun missingAudio_replacesThePlayer() {
        setContent(loaded(audioState = AudioState.Missing))

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_audio_missing)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.feature_voicenotes_impl_play)).assertDoesNotExist()
    }

    @Test
    fun idleRecordCard_modelChipOpensPicker_andRecordStarts() {
        setContent(loaded())

        composeRule.onNodeWithText("gemini-3.5-flash-lite").performClick()
        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_record)).performClick()

        assertEquals(
            listOf(VoiceNotesIntent.OpenModelPicker, VoiceNotesIntent.StartRecording),
            sentIntents,
        )
    }

    @Test
    fun recordingCard_showsTimer_andStopSendsStop() {
        setContent(loaded().copy(recorder = RecorderState.Recording("r", 192.seconds, 40)))

        composeRule.onNodeWithText("03:12").assertIsDisplayed()
            .assertTextContains(string(R.string.feature_voicenotes_impl_recording_label))
        composeRule.onNodeWithContentDescription(string(R.string.feature_voicenotes_impl_stop)).performClick()

        assertEquals(listOf<VoiceNotesIntent>(VoiceNotesIntent.StopRecording), sentIntents)
    }

    @Test
    fun todoTab_showsPlaceholder() {
        setContent(loaded().copy(tab = VoiceNotesTab.Todo))

        composeRule.onNodeWithText(string(R.string.feature_voicenotes_impl_todo_empty)).assertIsDisplayed()
    }
}
