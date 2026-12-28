package com.thekalpeshpawar.recap.feature.voicenotes.impl

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.ui.CollectEffects
import com.thekalpeshpawar.recap.core.ui.ModelPickerSheet
import com.thekalpeshpawar.recap.feature.voicenotes.impl.components.RecordCard
import com.thekalpeshpawar.recap.feature.voicenotes.impl.components.VoiceNoteCard
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

/** Main screen: collects the ViewModel's state and effects, asks for permissions and shows snackbars. */
@Composable
internal fun VoiceNotesScreen(
    onOpenNote: (String) -> Unit,
    onOpenSettings: () -> Unit,
    todoTab: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: VoiceNotesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var microphoneDenied by rememberSaveable { mutableStateOf(false) }
    val noteDeleted = stringResource(R.string.feature_voicenotes_impl_note_deleted)
    val undo = stringResource(R.string.feature_voicenotes_impl_undo)
    val playFailed = stringResource(R.string.feature_voicenotes_impl_play_failed)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        if (results[Manifest.permission.RECORD_AUDIO] == true) {
            viewModel.onIntent(VoiceNotesIntent.StartRecording)
        } else {
            microphoneDenied = true
        }
    }

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is VoiceNotesEffect.NavigateToNote -> onOpenNote(effect.recordingId)
            VoiceNotesEffect.NavigateToSettings -> onOpenSettings()
            is VoiceNotesEffect.ShowNoteDeleted -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = noteDeleted,
                    actionLabel = undo,
                    duration = SnackbarDuration.Short,
                )
                viewModel.onIntent(
                    if (result == SnackbarResult.ActionPerformed) {
                        VoiceNotesIntent.UndoDelete
                    } else {
                        VoiceNotesIntent.ConfirmDelete(effect.recordingId)
                    },
                )
            }
            VoiceNotesEffect.ShowPlayFailed -> scope.launch { snackbarHostState.showSnackbar(playFailed) }
        }
    }

    VoiceNotesContent(
        state = state,
        onIntent = { intent ->
            if (intent == VoiceNotesIntent.StartRecording) {
                microphoneDenied = false
                if (
                    context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                ) {
                    viewModel.onIntent(intent)
                } else {
                    permissionLauncher.launch(
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            arrayOf(Manifest.permission.RECORD_AUDIO)
                        },
                    )
                }
            } else {
                viewModel.onIntent(intent)
            }
        },
        modifier = modifier,
        snackbarHostState = snackbarHostState,
        microphoneDenied = microphoneDenied,
        onOpenAppSettings = {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null),
                ),
            )
        },
        todoTab = todoTab,
    )
}

/** Stateless content of [VoiceNotesScreen]: top bar, tabs, the list or a placeholder, and the record card. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VoiceNotesContent(
    state: VoiceNotesState,
    onIntent: (VoiceNotesIntent) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    microphoneDenied: Boolean = false,
    onOpenAppSettings: () -> Unit = {},
    todoTab: @Composable () -> Unit = {
        EmptyMessage(icon = Icons.Filled.Checklist, text = R.string.feature_voicenotes_impl_todo_empty, hint = null)
    },
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.feature_voicenotes_impl_app_name)) },
                actions = {
                    IconButton(onClick = { onIntent(VoiceNotesIntent.OpenSettings) }) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(R.string.feature_voicenotes_impl_settings),
                        )
                    }
                },
            )
        },
        bottomBar = {
            RecordCard(
                recorder = state.recorder,
                recordModel = state.recordModel,
                microphoneDenied = microphoneDenied,
                onPickModel = { onIntent(VoiceNotesIntent.OpenModelPicker) },
                onRecord = { onIntent(VoiceNotesIntent.StartRecording) },
                onPauseResume = { onIntent(VoiceNotesIntent.PauseResumeRecording) },
                onStop = { onIntent(VoiceNotesIntent.StopRecording) },
                onOpenAppSettings = onOpenAppSettings,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding)) {
            PrimaryTabRow(selectedTabIndex = state.tab.ordinal) {
                Tab(
                    selected = state.tab == VoiceNotesTab.VoiceNotes,
                    onClick = { onIntent(VoiceNotesIntent.SelectTab(VoiceNotesTab.VoiceNotes)) },
                    text = { Text(stringResource(R.string.feature_voicenotes_impl_tab_voice_notes)) },
                )
                Tab(
                    selected = state.tab == VoiceNotesTab.Todo,
                    onClick = { onIntent(VoiceNotesIntent.SelectTab(VoiceNotesTab.Todo)) },
                    text = { Text(stringResource(R.string.feature_voicenotes_impl_tab_todo)) },
                )
            }
            when {
                state.tab == VoiceNotesTab.Todo -> todoTab()

                state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                state.groups.isEmpty() -> EmptyMessage(
                    icon = Icons.Filled.Mic,
                    text = R.string.feature_voicenotes_impl_empty,
                    hint = R.string.feature_voicenotes_impl_empty_hint,
                )

                else -> VoiceNotesList(state = state, onIntent = onIntent)
            }
        }
    }
    if (state.isModelPickerOpen) {
        ModelPickerSheet(
            title = stringResource(R.string.feature_voicenotes_impl_choose_model),
            note = stringResource(R.string.feature_voicenotes_impl_model_note),
            models = DefaultModels.VERIFIED,
            selected = state.recordModel,
            defaultModel = state.defaultModel,
            onPick = { onIntent(VoiceNotesIntent.PickModel(it)) },
            onDismiss = { onIntent(VoiceNotesIntent.CloseModelPicker) },
        )
    }
}

@Composable
private fun VoiceNotesList(state: VoiceNotesState, onIntent: (VoiceNotesIntent) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.groups.forEach { group ->
            item(key = group.header.toString()) {
                Text(
                    text = group.header.label(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(group.items, key = { it.card.recordingId }) { item ->
                val positionalThreshold = SwipeToDismissBoxDefaults.positionalThreshold
                val dismissState = remember(item.card.recordingId) {
                    SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, positionalThreshold)
                }
                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = { DeleteBackground() },
                    enableDismissFromStartToEnd = false,
                    onDismiss = { onIntent(VoiceNotesIntent.SwipeDelete(item.card.recordingId)) },
                ) {
                    VoiceNoteCard(
                        item = item,
                        playback = state.playback,
                        onTogglePlay = { onIntent(VoiceNotesIntent.TogglePlay(item.card.recordingId)) },
                        onOpenNote = { onIntent(VoiceNotesIntent.OpenNote(item.card.recordingId)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DeleteBackground() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.large)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(
            imageVector = Icons.Filled.Delete,
            contentDescription = stringResource(R.string.feature_voicenotes_impl_delete),
            tint = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@Composable
private fun EmptyMessage(icon: ImageVector, @StringRes text: Int, @StringRes hint: Int?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (hint != null) {
            Text(
                text = stringResource(hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** The text above a group, e.g. "Today" or "Mon, 6 Oct". */
@Composable
private fun DateHeader.label(): String = when (this) {
    DateHeader.Today -> stringResource(R.string.feature_voicenotes_impl_today)
    DateHeader.Yesterday -> stringResource(R.string.feature_voicenotes_impl_yesterday)
    is DateHeader.Day -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
}

@Preview
@Composable
private fun VoiceNotesContentEmptyPreview() {
    RecapTheme {
        VoiceNotesContent(
            state = VoiceNotesState(isLoading = false, recordModel = DefaultModels.TRANSCRIPTION),
            onIntent = {},
        )
    }
}
