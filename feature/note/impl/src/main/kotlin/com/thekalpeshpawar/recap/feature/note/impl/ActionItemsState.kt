package com.thekalpeshpawar.recap.feature.note.impl

import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.VoiceNote

/** What the action items section of the Summary tab shows above or instead of its items. */
sealed interface ActionItemsSection {
    /** Never requested: the Generate action items button. */
    data object NotRequested : ActionItemsSection

    /** A request is queued or running. */
    data object InProgress : ActionItemsSection

    /** A request is queued while the phone is offline. */
    data object WaitingForNetwork : ActionItemsSection

    /** The last request failed with [reason], e.g. "API_ERROR"; null when none was stored. */
    data class Failed(val reason: String?) : ActionItemsSection

    /** The model found no tasks in the recording. */
    data object NoneFound : ActionItemsSection

    /** The items are shown. */
    data object Ready : ActionItemsSection
}

/** The action items section for [note] with [itemCount] stored items, while [isOnline] tells waiting apart. */
fun actionItemsSection(note: VoiceNote, itemCount: Int, isOnline: Boolean): ActionItemsSection =
    when (note.actionItemStatus) {
        ActionItemStatus.NONE -> ActionItemsSection.NotRequested
        ActionItemStatus.PENDING -> if (isOnline) ActionItemsSection.InProgress else ActionItemsSection.WaitingForNetwork
        ActionItemStatus.PROCESSING -> ActionItemsSection.InProgress
        ActionItemStatus.FAILED -> ActionItemsSection.Failed(note.actionItemFailureReason)
        ActionItemStatus.READY -> if (itemCount == 0) ActionItemsSection.NoneFound else ActionItemsSection.Ready
    }
