package com.thekalpeshpawar.recap.feature.note.impl

import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.playback.PlaybackState

/** The two tabs under the audio card. */
enum class NoteTab { Summary, Transcription }

/** What the open model picker is for: which job it requests. */
enum class PickerFor { RegenerateTranscription, RegenerateSummary, RetryWithModel }

/** A dialog shown over the note. */
enum class NoteDialog { Rename, Delete, ReplaceActionItems }

/**
 * UI state of the note screen.
 *
 * @property isLoading true until the note has been read once.
 * @property note the recording and its text; null while loading or after it was deleted.
 * @property status the message card for processing, e.g. [NoteStatus.WaitingForQuota].
 * @property regenerating the tab whose text is being regenerated.
 * @property audioState whether the audio file still exists.
 * @property tab the selected tab.
 * @property playback what the shared player is playing.
 * @property picker what the open model picker is for; null when closed.
 * @property pickerDefault the model the picker marks as the default, e.g. "gemini-3.8-flash".
 * @property dialog the open dialog; null when none.
 * @property actionItems the note's action items in the model's order.
 * @property actionItemsSection what the action items section shows besides the items.
 */
data class NoteState(
    val isLoading: Boolean = true,
    val note: VoiceNote? = null,
    val status: NoteStatus = NoteStatus.Ready,
    val regenerating: Regenerating = Regenerating.None,
    val audioState: AudioState = AudioState.Missing,
    val tab: NoteTab = NoteTab.Summary,
    val playback: PlaybackState = PlaybackState(),
    val picker: PickerFor? = null,
    val pickerDefault: String = "",
    val dialog: NoteDialog? = null,
    val actionItems: List<ActionItem> = emptyList(),
    val actionItemsSection: ActionItemsSection = ActionItemsSection.NotRequested,
)

/** The job a picker requests: a full request for the transcription, a text-only one for the summary. */
fun PickerFor.job(note: VoiceNote?): ProcessingJob = when (this) {
    PickerFor.RegenerateTranscription -> ProcessingJob.FULL
    PickerFor.RegenerateSummary -> ProcessingJob.SUMMARY
    PickerFor.RetryWithModel -> note?.processingJob ?: ProcessingJob.FULL
}
