package com.thekalpeshpawar.recap.feature.note.impl.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.feature.note.impl.ActionItemsSection
import com.thekalpeshpawar.recap.feature.note.impl.R
import java.time.format.DateTimeFormatter

/**
 * The action items part of the Summary tab: header, status, the checklist, and the actions to generate or regenerate.
 *
 * @param canGenerate whether the note has a transcript to generate from.
 */
@Composable
internal fun ActionItemsSection(
    section: ActionItemsSection,
    items: List<ActionItem>,
    canGenerate: Boolean,
    onGenerate: () -> Unit,
    onRegenerate: () -> Unit,
    onToggle: (ActionItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.feature_note_impl_action_items),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (section == ActionItemsSection.Ready || section == ActionItemsSection.NoneFound) {
                TextButton(onClick = onRegenerate, enabled = canGenerate) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Text(stringResource(R.string.feature_note_impl_regenerate_action_items), Modifier.padding(start = 8.dp))
                }
            }
        }
        when (section) {
            ActionItemsSection.NotRequested -> {
                Text(
                    text = stringResource(R.string.feature_note_impl_action_items_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                FilledTonalButton(onClick = onGenerate, enabled = canGenerate) {
                    Text(stringResource(R.string.feature_note_impl_generate_action_items))
                }
            }
            ActionItemsSection.InProgress -> MessageCard(
                text = stringResource(R.string.feature_note_impl_generating_action_items),
                containerColor = colors.secondaryContainer,
                showProgress = true,
            )
            ActionItemsSection.WaitingForNetwork -> MessageCard(
                text = stringResource(R.string.feature_note_impl_action_items_waiting_network),
                containerColor = colors.surfaceContainerHigh,
            )
            is ActionItemsSection.Failed -> MessageCard(
                text = section.reason?.let { stringResource(R.string.feature_note_impl_action_items_failed, it) }
                    ?: stringResource(R.string.feature_note_impl_action_items_failed_unknown),
                containerColor = colors.errorContainer,
                actionLabel = stringResource(R.string.feature_note_impl_try_again),
                onAction = onGenerate,
            )
            ActionItemsSection.NoneFound -> Text(
                text = stringResource(R.string.feature_note_impl_action_items_none),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            ActionItemsSection.Ready -> Unit
        }
        items.forEach { item -> ActionItemRow(item = item, onToggle = { onToggle(item) }) }
    }
}

@Composable
private fun ActionItemRow(item: ActionItem, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
    ) {
        Row(modifier = Modifier.padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)) {
            Checkbox(checked = item.done, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.task,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (item.done) colors.onSurfaceVariant else colors.onSurface,
                    textDecoration = if (item.done) TextDecoration.LineThrough else null,
                )
                TaskChips(owner = item.owner, dueDate = item.dueDate)
            }
        }
    }
}

/** The owner and due date of a task as small chips; nothing when both are missing. */
@Composable
internal fun TaskChips(owner: String?, dueDate: java.time.LocalDate?) {
    if (owner == null && dueDate == null) return
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (owner != null) {
            AssistChip(
                onClick = {},
                label = { Text(owner) },
                enabled = false,
                colors = chipColors(),
                modifier = Modifier.clearAndSetSemantics { contentDescription = owner },
            )
        }
        if (dueDate != null) {
            val date = dueDate.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
            AssistChip(
                onClick = {},
                label = { Text(date) },
                leadingIcon = { Icon(Icons.Outlined.CalendarToday, contentDescription = null, Modifier.size(16.dp)) },
                enabled = false,
                colors = chipColors(),
                modifier = Modifier.clearAndSetSemantics { contentDescription = date },
            )
        }
    }
}

@Composable
private fun chipColors() = AssistChipDefaults.assistChipColors(
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledLeadingIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
)
