package com.thekalpeshpawar.recap.feature.note.impl

import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class NoteContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun enableAccessibilityChecks() = composeRule.enableAccessibilityChecks()

    private val sentIntents = mutableListOf<NoteIntent>()

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private val note = VoiceNote(
        recordingId = "note-1",
        title = "Sprint planning sync",
        titleEditedByUser = false,
        createdAt = Instant.parse("2026-10-13T05:12:00Z"),
        updatedAt = Instant.parse("2026-10-13T05:12:00Z"),
        duration = 100.seconds,
        audioPath = "/a.m4a",
        waveform = emptyList(),
        processingModel = null,
        processingStatus = ProcessingStatus.READY,
        processingJob = null,
        failureReason = null,
        waitingReason = null,
        waitingModel = null,
        transientFailures = 0,
        remoteFileUri = null,
        remoteFileExpiresAt = null,
        actionItemStatus = ActionItemStatus.NONE,
        actionItemTransientFailures = 0,
        actionItemFailureReason = null,
        transcript = "Hello there",
        summary = "A greeting.",
    )

    private fun show(state: NoteState) {
        composeRule.setContent {
            RecapTheme(darkTheme = false) {
                NoteContent(state = state, onIntent = { sentIntents += it }, onBack = {})
            }
        }
    }

    private fun ready(audio: AudioState = AudioState.Available) =
        NoteState(isLoading = false, note = note, audioState = audio)

    @Test
    fun readyNoteShowsTitleSummaryAndSwitchesTabs() {
        show(ready())

        composeRule.onNodeWithText("Sprint planning sync").assertIsDisplayed()
        composeRule.onNodeWithText("A greeting.").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_tab_transcription)).performClick()

        assertEquals(listOf<NoteIntent>(NoteIntent.SelectTab(NoteTab.Transcription)), sentIntents)
    }

    @Test
    fun transcriptionTabCopiesAndOpensThePickerForTheTranscription() {
        show(ready().copy(tab = NoteTab.Transcription))

        composeRule.onNodeWithText("Hello there").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_copy)).performClick()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_regenerate_transcription)).performClick()

        assertEquals(
            listOf(NoteIntent.CopyTranscript, NoteIntent.OpenPicker(PickerFor.RegenerateTranscription)),
            sentIntents,
        )
    }

    @Test
    fun missingAudioShowsItsCardAndBlocksTranscriptionRegeneration() {
        show(ready(AudioState.Missing).copy(tab = NoteTab.Transcription))

        composeRule.onNodeWithText(string(R.string.feature_note_impl_audio_missing)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_regenerate_transcription)).assertIsNotEnabled()
    }

    @Test
    fun regeneratingSummaryShowsProgressAndBlocksAnotherRegeneration() {
        show(ready().copy(regenerating = Regenerating.Summary))

        composeRule.onNodeWithText(string(R.string.feature_note_impl_regenerating_summary)).assertIsDisplayed()
        composeRule.onNodeWithText("A greeting.").assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_regenerate_summary)).assertIsNotEnabled()
    }

    @Test
    fun failedCardSendsTryAgain() {
        show(ready().copy(status = NoteStatus.Failed("the model returned an error")))

        composeRule.onNodeWithText(
            string(R.string.feature_note_impl_failed, "the model returned an error"),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_try_again)).performClick()

        assertEquals(listOf<NoteIntent>(NoteIntent.TryAgain), sentIntents)
    }

    @Test
    fun quotaCardOpensThePickerForTheRetry() {
        show(ready().copy(status = NoteStatus.WaitingForQuota("gemini-3.5-flash-lite")))

        composeRule.onNodeWithText(
            string(R.string.feature_note_impl_waiting_quota, "gemini-3.5-flash-lite"),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_change_model)).performClick()

        assertEquals(listOf<NoteIntent>(NoteIntent.OpenPicker(PickerFor.RetryWithModel)), sentIntents)
    }

    @Test
    fun menuOpensRenameAndDeleteAndDisablesShareWithoutAudio() {
        show(ready(AudioState.Missing))

        composeRule.onNodeWithContentDescription(string(R.string.feature_note_impl_more)).performClick()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_share_audio)).assertIsNotEnabled()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_rename)).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.feature_note_impl_more)).performClick()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_delete)).performClick()

        assertEquals(
            listOf<NoteIntent>(
                NoteIntent.OpenDialog(NoteDialog.Rename),
                NoteIntent.OpenDialog(NoteDialog.Delete),
            ),
            sentIntents,
        )
    }

    @Test
    fun renameDialogDisablesSaveForABlankTitleAndSendsTheNewTitle() {
        show(ready().copy(dialog = NoteDialog.Rename))

        val field = composeRule.onNode(hasSetTextAction())
        field.performTextReplacement("   ")
        composeRule.onNodeWithText(string(R.string.feature_note_impl_title_blank)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_save)).assertIsNotEnabled()

        field.performTextReplacement("Weekly review")
        composeRule.onNodeWithText(string(R.string.feature_note_impl_save)).assertIsEnabled().performClick()

        assertEquals(listOf<NoteIntent>(NoteIntent.Rename("Weekly review")), sentIntents)
    }

    @Test
    fun deleteDialogNamesTheNoteAndSendsDelete() {
        show(ready().copy(dialog = NoteDialog.Delete))

        composeRule.onNodeWithText(
            string(R.string.feature_note_impl_delete_title, "Sprint planning sync"),
        ).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_delete)).performClick()

        assertEquals(listOf<NoteIntent>(NoteIntent.Delete), sentIntents)
    }

    @Test
    fun generateIsOfferedBeforeAnyItemsExist() {
        show(ready())

        composeRule.onNodeWithText(string(R.string.feature_note_impl_generate_action_items)).performClick()

        assertEquals(listOf<NoteIntent>(NoteIntent.GenerateActionItems), sentIntents)
    }

    @Test
    fun itemsCanBeTickedAndRegeneratedThroughTheDialog() {
        val item = com.thekalpeshpawar.recap.core.model.ActionItem("x", "note-1", 0, "Book the demo room", "Me", null, false)
        show(ready().copy(actionItems = listOf(item), actionItemsSection = ActionItemsSection.Ready))

        composeRule.onNodeWithText("Book the demo room").assertIsDisplayed()
        composeRule.onNode(androidx.compose.ui.test.isToggleable()).performClick()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_regenerate_action_items)).performClick()

        assertEquals(
            listOf(NoteIntent.ToggleActionItem("x", done = true), NoteIntent.OpenDialog(NoteDialog.ReplaceActionItems)),
            sentIntents,
        )
    }

    @Test
    fun replaceDialogConfirmsTheReplacement() {
        show(ready().copy(dialog = NoteDialog.ReplaceActionItems, actionItemsSection = ActionItemsSection.Ready))

        composeRule.onNodeWithText(string(R.string.feature_note_impl_replace_items_text)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_replace)).performClick()

        assertEquals(listOf<NoteIntent>(NoteIntent.ConfirmReplaceActionItems), sentIntents)
    }

    @Test
    fun failedActionItemsOfferTryAgain() {
        show(ready().copy(actionItemsSection = ActionItemsSection.Failed("busy")))

        composeRule.onNodeWithText(string(R.string.feature_note_impl_action_items_failed, "busy")).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_note_impl_try_again)).performClick()

        assertEquals(listOf<NoteIntent>(NoteIntent.GenerateActionItems), sentIntents)
    }

    @Test
    fun theWaveformIsAnAdjustablePlaybackPositionForAccessibilityServices() {
        show(ready())

        val waveform = composeRule.onNodeWithContentDescription(string(R.string.feature_note_impl_playback_position))
        waveform.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "0:00 / 1:40"))
        waveform.performSemanticsAction(SemanticsActions.SetProgress) { it(0.5f) }

        assertEquals(listOf<NoteIntent>(NoteIntent.Seek(0.5f)), sentIntents)
    }
}
