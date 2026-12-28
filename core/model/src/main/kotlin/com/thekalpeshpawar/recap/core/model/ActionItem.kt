package com.thekalpeshpawar.recap.core.model

import java.time.LocalDate

/**
 * One task generated from a note's transcript.
 *
 * @property actionItemId unique id, a UUID.
 * @property recordingId id of the note it was generated from.
 * @property position order in the model's answer, from 0.
 * @property task what has to be done, e.g. "Book the demo room".
 * @property owner who does it: "Me" for the speaker, a stated name, or null when unknown.
 * @property dueDate the day it is due, e.g. 2026-10-16; null when none was stated.
 * @property done whether the task is ticked.
 */
data class ActionItem(
    val actionItemId: String,
    val recordingId: String,
    val position: Int,
    val task: String,
    val owner: String?,
    val dueDate: LocalDate?,
    val done: Boolean,
)

/**
 * A task before it is stored: one entry of a generated answer.
 *
 * @property task what has to be done.
 * @property owner who does it, or null.
 * @property dueDate the day it is due, or null.
 */
data class NewActionItem(
    val task: String,
    val owner: String?,
    val dueDate: LocalDate?,
)

/**
 * A task as the To-do tab shows it, with the title of its note.
 *
 * @property item the task.
 * @property noteTitle title of the note it belongs to, e.g. "Sprint planning sync".
 */
data class TodoItem(
    val item: ActionItem,
    val noteTitle: String,
)

/**
 * Undone tasks due on one day, for the daily reminder.
 *
 * @property count how many tasks are due.
 * @property firstTask text of the first of them; null when [count] is 0.
 */
data class TasksDue(
    val count: Int,
    val firstTask: String?,
)
