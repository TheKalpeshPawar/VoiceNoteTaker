package com.thekalpeshpawar.recap.feature.todo.impl.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.recap.core.model.TodoItem
import com.thekalpeshpawar.recap.core.ui.SheetDragHandle
import com.thekalpeshpawar.recap.feature.todo.impl.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Bottom sheet to change the text and due date of [todo]; Save is disabled while the text is blank. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TaskEditSheet(
    todo: TodoItem,
    onSave: (task: String, dueDate: LocalDate?) -> Unit,
    onDismiss: () -> Unit,
) {
    var task by rememberSaveable(todo.item.actionItemId) { mutableStateOf(todo.item.task) }
    var dueDate by rememberSaveable(todo.item.actionItemId) { mutableStateOf(todo.item.dueDate) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, dragHandle = { SheetDragHandle() }) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = task,
                onValueChange = { task = it },
                label = { Text(stringResource(R.string.feature_todo_impl_task_label)) },
                isError = task.isBlank(),
                supportingText = { if (task.isBlank()) Text(stringResource(R.string.feature_todo_impl_task_blank)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { pickingDate = true }) {
                    Icon(Icons.Outlined.CalendarToday, contentDescription = null)
                    Text(
                        text = dueDate?.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
                            ?: stringResource(R.string.feature_todo_impl_add_due_date),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                if (dueDate != null) {
                    TextButton(onClick = { dueDate = null }) { Text(stringResource(R.string.feature_todo_impl_clear_date)) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.feature_todo_impl_cancel)) }
                Button(onClick = { onSave(task, dueDate) }, enabled = task.isNotBlank()) {
                    Text(stringResource(R.string.feature_todo_impl_save))
                }
            }
        }
    }

    if (pickingDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = dueDate?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
        )
        DatePickerDialog(
            onDismissRequest = { pickingDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        dueDate = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    pickingDate = false
                }) { Text(stringResource(R.string.feature_todo_impl_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pickingDate = false }) { Text(stringResource(R.string.feature_todo_impl_cancel)) }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
