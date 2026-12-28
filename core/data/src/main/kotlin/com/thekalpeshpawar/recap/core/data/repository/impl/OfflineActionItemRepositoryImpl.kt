package com.thekalpeshpawar.recap.core.data.repository.impl

import com.thekalpeshpawar.recap.core.data.repository.ActionItemRepository
import com.thekalpeshpawar.recap.core.database.dao.ActionItemDao
import com.thekalpeshpawar.recap.core.database.model.ActionItemEntity
import com.thekalpeshpawar.recap.core.database.model.asExternalModel
import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import com.thekalpeshpawar.recap.core.model.NewActionItem
import com.thekalpeshpawar.recap.core.model.TasksDue
import com.thekalpeshpawar.recap.core.model.TodoItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Clock

/** [ActionItemRepository] over Room. */
class OfflineActionItemRepositoryImpl @Inject constructor(
    private val clock: Clock,
    private val actionItemDao: ActionItemDao,
) : ActionItemRepository {

    override fun observeActionItems(recordingId: String): Flow<List<ActionItem>> =
        actionItemDao.observeForRecording(recordingId).map { rows -> rows.map { it.asExternalModel() } }

    override fun observeAllActionItems(): Flow<List<TodoItem>> =
        actionItemDao.observeAllWithNote().map { rows -> rows.map { it.asExternalModel() } }

    override suspend fun replaceActionItems(recordingId: String, items: List<NewActionItem>) {
        val rows = items.mapIndexed { index, item ->
            ActionItemEntity(
                actionItemId = UUID.randomUUID().toString(),
                recordingId = recordingId,
                position = index,
                task = item.task,
                owner = item.owner,
                dueDate = item.dueDate?.toString(),
                done = false,
            )
        }
        actionItemDao.replace(recordingId, rows, now())
    }

    override suspend fun setDone(id: String, done: Boolean) = actionItemDao.setDone(id, done)

    override suspend fun updateActionItem(id: String, task: String, dueDate: LocalDate?) =
        actionItemDao.update(id, task, dueDate?.toString())

    override suspend fun deleteActionItem(id: String) = actionItemDao.delete(id)

    override suspend fun tasksDueOn(date: LocalDate): TasksDue {
        val day = date.toString()
        val count = actionItemDao.countUndoneDueOn(day)
        return TasksDue(count = count, firstTask = if (count > 0) actionItemDao.firstUndoneDueOn(day) else null)
    }

    override suspend fun markRequested(recordingId: String) = actionItemDao.requestActionItems(recordingId, now())

    override suspend fun setStatus(recordingId: String, status: ActionItemStatus) =
        actionItemDao.setStatus(recordingId, status.name, now())

    override suspend fun addTransientFailure(recordingId: String): Int {
        actionItemDao.incrementTransientFailures(recordingId)
        return actionItemDao.transientFailures(recordingId) ?: 0
    }

    override suspend fun fail(recordingId: String, reason: String) = actionItemDao.fail(recordingId, reason, now())

    private fun now(): Long = clock.now().toEpochMilliseconds()
}
