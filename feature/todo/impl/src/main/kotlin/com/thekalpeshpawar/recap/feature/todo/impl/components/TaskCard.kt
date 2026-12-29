package com.thekalpeshpawar.recap.feature.todo.impl.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.recap.core.model.TodoItem
import com.thekalpeshpawar.recap.feature.todo.impl.R
import java.time.format.DateTimeFormatter

/** One task in the To-do tab: checkbox, text, owner and due chips, its note's title, Edit and Delete. */
@Composable
internal fun TaskCard(
    todo: TodoItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenNote: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = todo.item
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
    ) {
        Row(modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.Top) {
            Checkbox(checked = item.done, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f).padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.task,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (item.done) colors.onSurfaceVariant else colors.onSurface,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    item.owner?.let { owner ->
                        AssistChip(
                            onClick = {},
                            enabled = false,
                            label = { Text(owner) },
                            colors = chipColors(),
                            modifier = Modifier.clearAndSetSemantics { contentDescription = owner },
                        )
                    }
                    item.dueDate?.let { date ->
                        val dateText = date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
                        AssistChip(
                            onClick = {},
                            enabled = false,
                            label = { Text(dateText) },
                            leadingIcon = {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null, Modifier.size(16.dp))
                            },
                            colors = chipColors(),
                            modifier = Modifier.clearAndSetSemantics { contentDescription = dateText },
                        )
                    }
                    val openNote = stringResource(R.string.feature_todo_impl_open_note, todo.noteTitle)
                    TextButton(onClick = onOpenNote, modifier = Modifier.semantics { contentDescription = openNote }) {
                        Text(todo.noteTitle, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.feature_todo_impl_edit))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.feature_todo_impl_delete))
            }
        }
    }
}

@Composable
private fun chipColors() = AssistChipDefaults.assistChipColors(
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledLeadingIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
)
