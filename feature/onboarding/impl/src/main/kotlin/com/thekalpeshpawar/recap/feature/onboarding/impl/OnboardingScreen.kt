package com.thekalpeshpawar.recap.feature.onboarding.impl

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.ui.ApiKeyField
import com.thekalpeshpawar.recap.core.ui.CollectEffects
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus
import com.thekalpeshpawar.recap.core.ui.ModelPickerSheet

/** Onboarding screen: collects the ViewModel's state and effects; [onFinished] opens the main screen. */
@Composable
internal fun OnboardingScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            OnboardingEffect.Finished -> onFinished()
            is OnboardingEffect.OpenUrl -> uriHandler.openUri(effect.url)
        }
    }
    OnboardingContent(state = state, onIntent = viewModel::onIntent, modifier = modifier)
}

/** Stateless onboarding content for [state]; sends every action to [onIntent]. */
@Composable
internal fun OnboardingContent(
    state: OnboardingState,
    onIntent: (OnboardingIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(modifier = modifier, color = colors.background) {
        Column(modifier = Modifier.statusBarsPadding().navigationBarsPadding()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.primary)
                    Text(
                        text = stringResource(R.string.feature_onboarding_impl_app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.primary,
                        modifier = Modifier.padding(start = 8.dp).weight(1f),
                    )
                    TextButton(onClick = { onIntent(OnboardingIntent.Skip) }) {
                        Text(stringResource(R.string.feature_onboarding_impl_skip))
                    }
                }
                Text(stringResource(R.string.feature_onboarding_impl_title), style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = stringResource(R.string.feature_onboarding_impl_intro),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
                Steps(onOpenAiStudio = { onIntent(OnboardingIntent.OpenAiStudio) })
                ApiKeyField(
                    value = state.key,
                    onValueChange = { onIntent(OnboardingIntent.KeyChanged(it)) },
                    status = state.keyStatus,
                )
                FilledTonalButton(
                    onClick = { onIntent(OnboardingIntent.CheckKey) },
                    enabled = state.key.isNotBlank() && state.keyStatus == KeyFieldStatus.NONE,
                    modifier = Modifier.align(Alignment.End),
                ) { Text(stringResource(R.string.feature_onboarding_impl_check)) }
                Text(
                    text = stringResource(R.string.feature_onboarding_impl_models),
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.onSurfaceVariant,
                )
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow),
                ) {
                    ModelRow(
                        title = R.string.feature_onboarding_impl_transcription,
                        note = R.string.feature_onboarding_impl_transcription_note,
                        model = state.transcriptionModel,
                        onClick = { onIntent(OnboardingIntent.OpenPicker(ModelPurpose.Transcription)) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    ModelRow(
                        title = R.string.feature_onboarding_impl_summary,
                        note = R.string.feature_onboarding_impl_summary_note,
                        model = state.summaryModel,
                        onClick = { onIntent(OnboardingIntent.OpenPicker(ModelPurpose.Summary)) },
                    )
                }
            }
            Button(
                onClick = { onIntent(OnboardingIntent.Done) },
                enabled = state.keyStatus != KeyFieldStatus.CHECKING,
                modifier = Modifier.fillMaxWidth().padding(24.dp).height(56.dp),
            ) { Text(stringResource(R.string.feature_onboarding_impl_done)) }
        }
    }
    state.picker?.let { purpose ->
        ModelPickerSheet(
            title = stringResource(
                if (purpose == ModelPurpose.Transcription) R.string.feature_onboarding_impl_transcription
                else R.string.feature_onboarding_impl_summary
            ),
            note = stringResource(R.string.feature_onboarding_impl_picker_note),
            models = DefaultModels.VERIFIED,
            selected = if (purpose == ModelPurpose.Transcription) state.transcriptionModel else state.summaryModel,
            defaultModel = if (purpose == ModelPurpose.Transcription) DefaultModels.TRANSCRIPTION else DefaultModels.SUMMARY,
            onPick = { onIntent(OnboardingIntent.PickModel(it)) },
            onDismiss = { onIntent(OnboardingIntent.ClosePicker) },
        )
    }
}

@Composable
private fun Steps(onOpenAiStudio: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLow)) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.feature_onboarding_impl_steps_title), style = MaterialTheme.typography.titleSmall)
            listOf(
                R.string.feature_onboarding_impl_step_1,
                R.string.feature_onboarding_impl_step_2,
                R.string.feature_onboarding_impl_step_3,
                R.string.feature_onboarding_impl_step_4,
            ).forEachIndexed { index, step ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(
                        modifier = Modifier.size(28.dp).background(colors.secondaryContainer, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) { Text("${index + 1}", style = MaterialTheme.typography.labelLarge) }
                    Text(stringResource(step), style = MaterialTheme.typography.bodyLarge)
                }
            }
            OutlinedButton(onClick = onOpenAiStudio, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.feature_onboarding_impl_get_key))
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun ModelRow(@StringRes title: Int, @StringRes note: Int, model: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = model,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp),
        )
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
    }
}
