package com.thekalpeshpawar.recap.feature.todo.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.recap.core.ui.CollectEffects
import com.thekalpeshpawar.recap.feature.todo.impl.components.TaskCard
import com.thekalpeshpawar.recap.feature.todo.impl.components.TaskEditSheet
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

/** The To-do tab of the main screen: every action item, grouped by due date. */
@Composable
fun TodoTab(
    onOpenNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: TodoViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deleted = stringResource(R.string.feature_todo_impl_task_deleted)
    val undo = stringResource(R.string.feature_todo_impl_undo)

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is TodoEffect.NavigateToNote -> onOpenNote(effect.recordingId)
            is TodoEffect.ShowDeleted -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(deleted, undo, duration = SnackbarDuration.Short)
                viewModel.onIntent(
                    if (result == SnackbarResult.ActionPerformed) TodoIntent.Undo(effect.id)
                    else TodoIntent.ConfirmDelete(effect.id)
                )
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        TodoContent(state = state, onIntent = viewModel::onIntent)
        SnackbarHost(snackbarHostState, Modifier.align(Alignment.BottomCenter))
    }
}

/** Stateless To-do content for [state]; sends every action to [onIntent]. */
@Composable
internal fun TodoContent(
    state: TodoState,
    onIntent: (TodoIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        state.isLoading -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.groups.isEmpty() -> Column(
            modifier = modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                Icons.Outlined.Checklist,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.feature_todo_impl_empty),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        else -> LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.groups.forEach { group ->
                item(key = group.header.toString()) {
                    Text(
                        text = group.header.label(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(group.items, key = { it.item.actionItemId }) { todo ->
                    val id = todo.item.actionItemId
                    TaskCard(
                        todo = todo,
                        onToggle = { onIntent(TodoIntent.Toggle(id, !todo.item.done)) },
                        onEdit = { onIntent(TodoIntent.OpenEdit(id)) },
                        onDelete = { onIntent(TodoIntent.Delete(id)) },
                        onOpenNote = { onIntent(TodoIntent.OpenNote(todo.item.recordingId)) },
                    )
                }
            }
        }
    }
    state.editing?.let { todo ->
        TaskEditSheet(
            todo = todo,
            onSave = { task, dueDate -> onIntent(TodoIntent.SaveEdit(task, dueDate)) },
            onDismiss = { onIntent(TodoIntent.CloseEdit) },
        )
    }
}

@Composable
private fun TodoHeader.label(): String = when (this) {
    TodoHeader.NoDueDate -> stringResource(R.string.feature_todo_impl_no_due_date)
    TodoHeader.Today -> stringResource(R.string.feature_todo_impl_today)
    TodoHeader.Tomorrow -> stringResource(R.string.feature_todo_impl_tomorrow)
    is TodoHeader.Due -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
}
