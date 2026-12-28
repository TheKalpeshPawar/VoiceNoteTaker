package com.thekalpeshpawar.recap.core.database.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.core.model.TodoItem
import java.time.LocalDate

/**
 * Row of the `action_items` table; deleted with its voice note.
 *
 * @property dueDate ISO date, e.g. "2026-10-16"; null when none was stated.
 */
@Entity(
    tableName = "action_items",
    foreignKeys = [
        ForeignKey(
            entity = VoiceNoteEntity::class,
            parentColumns = ["recordingId"],
            childColumns = ["recordingId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recordingId"), Index("dueDate")],
)
data class ActionItemEntity(
    @PrimaryKey val actionItemId: String,
    val recordingId: String,
    val position: Int,
    val task: String,
    val owner: String?,
    val dueDate: String?,
    val done: Boolean,
)

/**
 * An action item joined with its note's title, for the To-do tab.
 *
 * @property noteTitle title of the note the item belongs to.
 */
data class TodoRow(
    val actionItemId: String,
    val recordingId: String,
    val position: Int,
    val task: String,
    val owner: String?,
    val dueDate: String?,
    val done: Boolean,
    val noteTitle: String,
)

fun ActionItemEntity.asExternalModel() = ActionItem(
    actionItemId = actionItemId,
    recordingId = recordingId,
    position = position,
    task = task,
    owner = owner,
    dueDate = dueDate?.let(LocalDate::parse),
    done = done,
)

fun TodoRow.asExternalModel() = TodoItem(
    item = ActionItem(
        actionItemId = actionItemId,
        recordingId = recordingId,
        position = position,
        task = task,
        owner = owner,
        dueDate = dueDate?.let(LocalDate::parse),
        done = done,
    ),
    noteTitle = noteTitle,
)
