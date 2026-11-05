package com.thekalpeshpawar.recap.core.network.gemini

import kotlinx.serialization.Serializable

/**
 * Answer to a processing request.
 *
 * @property transcript spoken words, verbatim; empty when the recording has no speech.
 * @property title short English title, e.g. `"Sprint review"`; empty when there is no speech.
 * @property summary two to three English sentences; empty when there is no speech.
 */
@Serializable
data class ProcessingResult(
    val transcript: String,
    val title: String,
    val summary: String,
)

/**
 * Answer to a summary request.
 *
 * @property title short English title, e.g. `"Sprint review"`.
 * @property summary two to three English sentences.
 */
@Serializable
data class SummaryResult(
    val title: String,
    val summary: String,
)

/**
 * Answer to an action items request.
 *
 * @property actionItems tasks found in the transcript; empty when there are none.
 */
@Serializable
data class ActionItemsResult(
    val actionItems: List<ActionItemDto>,
)

/**
 * One task from an action items answer.
 *
 * @property task what has to be done, e.g. `"Book the demo room"`.
 * @property owner who does it: `"Me"` for the speaker, a stated name, or null.
 * @property dueDate due date as `YYYY-MM-DD`, e.g. `"2026-10-20"`; null when none was stated.
 */
@Serializable
data class ActionItemDto(
    val task: String,
    val owner: String? = null,
    val dueDate: String? = null,
)
