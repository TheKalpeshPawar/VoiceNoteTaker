package com.thekalpeshpawar.recap.feature.settings.impl.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.ThemeMode
import com.thekalpeshpawar.recap.core.ui.ModelPickerSheet
import com.thekalpeshpawar.recap.feature.settings.impl.ModelPurpose
import com.thekalpeshpawar.recap.feature.settings.impl.R
import com.thekalpeshpawar.recap.feature.settings.impl.SettingsIntent

/** Title of one settings section. */
@Composable
internal fun SectionHeader(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp),
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) { Column { content() } }
}

@Composable
private fun NavigationRow(title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
    }
}

/** The Transcription and Summaries and action items rows with the current default models. */
@Composable
internal fun ModelsCard(settings: AppSettings, onIntent: (SettingsIntent) -> Unit) {
    SettingsCard {
        NavigationRow(
            title = stringResource(R.string.feature_settings_impl_transcription),
            subtitle = modelLabel(settings.transcriptionModel, DefaultModels.TRANSCRIPTION),
            onClick = { onIntent(SettingsIntent.OpenPicker(ModelPurpose.Transcription)) },
        )
        HorizontalDivider()
        NavigationRow(
            title = stringResource(R.string.feature_settings_impl_summary),
            subtitle = modelLabel(settings.summaryModel, DefaultModels.SUMMARY),
            onClick = { onIntent(SettingsIntent.OpenPicker(ModelPurpose.Summary)) },
        )
    }
}

@Composable
private fun modelLabel(model: String, default: String): String =
    if (model == default) stringResource(R.string.feature_settings_impl_model_default, model) else model

/** The picker sheet for the default model of [purpose]. */
@Composable
internal fun ModelPicker(purpose: ModelPurpose, settings: AppSettings, onIntent: (SettingsIntent) -> Unit) {
    val transcription = purpose == ModelPurpose.Transcription
    ModelPickerSheet(
        title = stringResource(
            if (transcription) R.string.feature_settings_impl_transcription_picker
            else R.string.feature_settings_impl_summary_picker,
        ),
        note = stringResource(
            if (transcription) R.string.feature_settings_impl_transcription_picker_note
            else R.string.feature_settings_impl_summary_picker_note,
        ),
        models = DefaultModels.VERIFIED,
        selected = if (transcription) settings.transcriptionModel else settings.summaryModel,
        defaultModel = if (transcription) DefaultModels.TRANSCRIPTION else DefaultModels.SUMMARY,
        onPick = { onIntent(SettingsIntent.PickModel(it)) },
        onDismiss = { onIntent(SettingsIntent.ClosePicker) },
    )
}

/** The Task reminders switch, with a note when the phone blocks Recap's notifications. */
@Composable
internal fun RemindersCard(enabled: Boolean, notificationsBlocked: Boolean, onIntent: (SettingsIntent) -> Unit) {
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = enabled,
                    role = Role.Switch,
                    onValueChange = { onIntent(SettingsIntent.SetTaskReminders(it)) },
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.feature_settings_impl_task_reminders), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.feature_settings_impl_task_reminders_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = enabled, onCheckedChange = null)
        }
        if (notificationsBlocked) {
            HorizontalDivider()
            Row(
                modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.feature_settings_impl_notifications_blocked),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { onIntent(SettingsIntent.OpenNotificationSettings) }) {
                    Text(stringResource(R.string.feature_settings_impl_open_settings))
                }
            }
        }
    }
}

/** The Retries row showing the chosen strategy. */
@Composable
internal fun RetriesCard(strategy: RetryStrategy, onIntent: (SettingsIntent) -> Unit) {
    SettingsCard {
        NavigationRow(
            title = stringResource(R.string.feature_settings_impl_retries),
            subtitle = stringResource(strategy.label),
            onClick = { onIntent(SettingsIntent.OpenRetries) },
        )
    }
}

/** Dialog with one radio option per retry strategy, [selected] checked. */
@Composable
internal fun RetriesDialog(selected: RetryStrategy, onIntent: (SettingsIntent) -> Unit) {
    AlertDialog(
        onDismissRequest = { onIntent(SettingsIntent.DismissDialog) },
        title = { Text(stringResource(R.string.feature_settings_impl_retries)) },
        text = {
            Column(modifier = Modifier.selectableGroup()) {
                RetryStrategy.entries.forEach { strategy ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = strategy == selected,
                                role = Role.RadioButton,
                                onClick = { onIntent(SettingsIntent.PickRetryStrategy(strategy)) },
                            )
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = strategy == selected, onClick = null)
                        Column(modifier = Modifier.padding(start = 16.dp)) {
                            Text(stringResource(strategy.label), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = stringResource(strategy.description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.feature_settings_impl_retries_quota_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onIntent(SettingsIntent.DismissDialog) }) {
                Text(stringResource(R.string.feature_settings_impl_cancel))
            }
        },
    )
}

private val RetryStrategy.label: Int
    get() = when (this) {
        RetryStrategy.OFF -> R.string.feature_settings_impl_retry_off
        RetryStrategy.FIXED -> R.string.feature_settings_impl_retry_fixed
        RetryStrategy.LINEAR -> R.string.feature_settings_impl_retry_linear
        RetryStrategy.EXPONENTIAL -> R.string.feature_settings_impl_retry_exponential
    }

private val RetryStrategy.description: Int
    get() = when (this) {
        RetryStrategy.OFF -> R.string.feature_settings_impl_retry_off_description
        RetryStrategy.FIXED -> R.string.feature_settings_impl_retry_fixed_description
        RetryStrategy.LINEAR -> R.string.feature_settings_impl_retry_linear_description
        RetryStrategy.EXPONENTIAL -> R.string.feature_settings_impl_retry_exponential_description
    }

/** System, Light and Dark as one segmented button with [selected] chosen. */
@Composable
internal fun ThemeButtons(selected: ThemeMode, onIntent: (SettingsIntent) -> Unit) {
    val modes = ThemeMode.entries
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onIntent(SettingsIntent.PickTheme(mode)) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = modes.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(
                    stringResource(
                        when (mode) {
                            ThemeMode.SYSTEM -> R.string.feature_settings_impl_theme_system
                            ThemeMode.LIGHT -> R.string.feature_settings_impl_theme_light
                            ThemeMode.DARK -> R.string.feature_settings_impl_theme_dark
                        },
                    ),
                )
            }
        }
    }
}

/** The app name with [versionName], and the Open-source licences row. */
@Composable
internal fun AboutCard(versionName: String, onOpenLicences: () -> Unit) {
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.feature_settings_impl_app_name), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = stringResource(R.string.feature_settings_impl_version, versionName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Outlined.Mic, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        HorizontalDivider()
        NavigationRow(
            title = stringResource(R.string.feature_settings_impl_licences),
            subtitle = null,
            onClick = onOpenLicences,
        )
    }
}
