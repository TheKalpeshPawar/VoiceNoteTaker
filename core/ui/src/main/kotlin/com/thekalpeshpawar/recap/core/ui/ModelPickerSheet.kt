package com.thekalpeshpawar.recap.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Bottom sheet that picks a Gemini model for one recording or one request: the verified [models] and a custom model ID.
 *
 * @param title the sheet's heading, e.g. "Model for the next recording".
 * @param note the line under it, e.g. "Used for this request only".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPickerSheet(
    title: String,
    note: String,
    models: List<String>,
    selected: String,
    defaultModel: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var customId by rememberSaveable { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, dragHandle = { SheetDragHandle() }) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(text = note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            models.forEach { model ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(selected = model == selected, onClick = { onPick(model) }, role = Role.RadioButton)
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(selected = model == selected, onClick = null)
                    Text(text = model, modifier = Modifier.padding(start = 12.dp).weight(1f))
                    if (model == defaultModel) {
                        Text(
                            text = stringResource(R.string.core_ui_default),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = customId,
                    onValueChange = { customId = it },
                    label = { Text(stringResource(R.string.core_ui_custom_model)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onPick(customId.trim()) }, enabled = customId.isNotBlank()) {
                    Text(stringResource(R.string.core_ui_use_model))
                }
            }
        }
    }
}
