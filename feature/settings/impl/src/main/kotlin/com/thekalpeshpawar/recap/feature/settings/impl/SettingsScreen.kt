package com.thekalpeshpawar.recap.feature.settings.impl

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.ui.ApiKeyField
import com.thekalpeshpawar.recap.core.ui.CollectEffects
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus

/** Settings screen: collects the ViewModel's state and effects. */
@Composable
internal fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is SettingsEffect.OpenUrl -> uriHandler.openUri(effect.url)
        }
    }
    SettingsContent(state = state, onIntent = viewModel::onIntent, onBack = onBack, modifier = modifier)
}

/** Stateless settings content for [state]; sends every action to [onIntent]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsContent(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_settings_impl_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.feature_settings_impl_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.feature_settings_impl_api_key),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.keyState?.let { KeyCard(it, state.savedUnchecked, onIntent) }
        }
    }
    when (state.dialog) {
        SettingsDialog.KeyEntry -> KeyEntryDialog(state.entryStatus, onIntent)
        SettingsDialog.ConfirmRemove -> AlertDialog(
            onDismissRequest = { onIntent(SettingsIntent.DismissDialog) },
            title = { Text(stringResource(R.string.feature_settings_impl_remove_title)) },
            text = { Text(stringResource(R.string.feature_settings_impl_remove_text)) },
            confirmButton = {
                TextButton(onClick = { onIntent(SettingsIntent.ConfirmRemove) }) {
                    Text(stringResource(R.string.feature_settings_impl_remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(SettingsIntent.DismissDialog) }) {
                    Text(stringResource(R.string.feature_settings_impl_cancel))
                }
            },
        )
        null -> Unit
    }
}

@Composable
private fun KeyCard(keyState: ApiKeyState, savedUnchecked: Boolean, onIntent: (SettingsIntent) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Icon(Icons.Outlined.Key, contentDescription = null)
                Column {
                    when (keyState) {
                        is ApiKeyState.Present -> {
                            Text(
                                text = stringResource(R.string.feature_settings_impl_masked_key, keyState.lastFour),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(R.string.feature_settings_impl_stored),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        ApiKeyState.Absent -> {
                            Text(stringResource(R.string.feature_settings_impl_no_key), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = stringResource(R.string.feature_settings_impl_no_key_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (savedUnchecked) {
                Text(
                    text = stringResource(R.string.feature_settings_impl_saved_unchecked),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row {
                when (keyState) {
                    is ApiKeyState.Present -> {
                        TextButton(onClick = { onIntent(SettingsIntent.OpenKeyEntry) }) {
                            Text(stringResource(R.string.feature_settings_impl_replace))
                        }
                        TextButton(onClick = { onIntent(SettingsIntent.OpenRemove) }) {
                            Text(stringResource(R.string.feature_settings_impl_remove), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    ApiKeyState.Absent -> TextButton(onClick = { onIntent(SettingsIntent.OpenKeyEntry) }) {
                        Text(stringResource(R.string.feature_settings_impl_add))
                    }
                }
            }
            HorizontalDivider()
            TextButton(onClick = { onIntent(SettingsIntent.OpenAiStudio) }) {
                Text(stringResource(R.string.feature_settings_impl_get_key))
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun KeyEntryDialog(status: KeyFieldStatus, onIntent: (SettingsIntent) -> Unit) {
    var key by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { onIntent(SettingsIntent.DismissDialog) },
        title = { Text(stringResource(R.string.feature_settings_impl_key_dialog_title)) },
        text = { ApiKeyField(value = key, onValueChange = { key = it }, status = status) },
        confirmButton = {
            TextButton(
                onClick = { onIntent(SettingsIntent.SaveKey(key)) },
                enabled = key.isNotBlank() && status != KeyFieldStatus.CHECKING,
            ) { Text(stringResource(R.string.feature_settings_impl_save)) }
        },
        dismissButton = {
            TextButton(onClick = { onIntent(SettingsIntent.DismissDialog) }) {
                Text(stringResource(R.string.feature_settings_impl_cancel))
            }
        },
    )
}
