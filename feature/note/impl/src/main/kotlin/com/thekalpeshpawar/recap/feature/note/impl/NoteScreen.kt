package com.thekalpeshpawar.recap.feature.note.impl

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.ui.CollectEffects
import com.thekalpeshpawar.recap.core.ui.ModelPickerSheet
import com.thekalpeshpawar.recap.feature.note.impl.components.ActionItemsSection
import com.thekalpeshpawar.recap.feature.note.impl.components.AudioCard
import com.thekalpeshpawar.recap.feature.note.impl.components.MessageCard
import com.thekalpeshpawar.recap.feature.note.impl.components.toClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Note screen: collects the ViewModel's state and effects, copies, shares and shows snackbars. */
@Composable
internal fun NoteScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NoteViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copied = stringResource(R.string.feature_note_impl_transcript_copied)
    val playFailed = stringResource(R.string.feature_note_impl_play_failed)

    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            NoteEffect.NavigateBack -> onBack()
            NoteEffect.NavigateToSettings -> onOpenSettings()
            is NoteEffect.CopyToClipboard -> scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("transcript", effect.text)))
                snackbarHostState.showSnackbar(copied)
            }
            is NoteEffect.ShareAudio -> scope.launch {
                val intent = withContext(Dispatchers.IO) { audioShareIntent(context, effect.audioPath, effect.title) }
                context.startActivity(intent)
            }
            NoteEffect.ShowPlayFailed -> scope.launch { snackbarHostState.showSnackbar(playFailed) }
        }
    }

    NoteContent(
        state = state,
        onIntent = viewModel::onIntent,
        onBack = onBack,
        snackbarHostState = snackbarHostState,
        modifier = modifier,
    )
}

/** Stateless content of [NoteScreen]: top bar with the menu, title, audio card, status card, tabs, dialogs and picker. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteContent(
    state: NoteState,
    onIntent: (NoteIntent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var menuOpen by remember { mutableStateOf(false) }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.feature_note_impl_back))
                    }
                },
                actions = {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, stringResource(R.string.feature_note_impl_more))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.feature_note_impl_rename)) },
                            onClick = {
                                menuOpen = false
                                onIntent(NoteIntent.OpenDialog(NoteDialog.Rename))
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.feature_note_impl_share_audio)) },
                            enabled = state.audioState == AudioState.Available,
                            onClick = {
                                menuOpen = false
                                onIntent(NoteIntent.ShareAudio)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.feature_note_impl_delete)) },
                            onClick = {
                                menuOpen = false
                                onIntent(NoteIntent.OpenDialog(NoteDialog.Delete))
                            },
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val note = state.note
        if (state.isLoading || note == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                if (state.isLoading) CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(text = note.title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = stringResource(
                        R.string.feature_note_impl_date_time_duration,
                        note.dayLabel(),
                        note.clockTime(),
                        note.duration.toClock(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AudioCard(
                note = note,
                audioState = state.audioState,
                playback = state.playback,
                onTogglePlay = { onIntent(NoteIntent.TogglePlay) },
                onSeek = { onIntent(NoteIntent.Seek(it)) },
            )
            StatusCard(state.status, onIntent)
            PrimaryTabRow(selectedTabIndex = state.tab.ordinal) {
                Tab(
                    selected = state.tab == NoteTab.Summary,
                    onClick = { onIntent(NoteIntent.SelectTab(NoteTab.Summary)) },
                    text = { Text(stringResource(R.string.feature_note_impl_tab_summary)) },
                )
                Tab(
                    selected = state.tab == NoteTab.Transcription,
                    onClick = { onIntent(NoteIntent.SelectTab(NoteTab.Transcription)) },
                    text = { Text(stringResource(R.string.feature_note_impl_tab_transcription)) },
                )
            }
            when (state.tab) {
                NoteTab.Summary -> SummaryTab(state, note, onIntent)
                NoteTab.Transcription -> TranscriptionTab(state, note, onIntent)
            }
        }
    }
    NoteDialogs(state, onIntent)
    state.picker?.let {
        ModelPickerSheet(
            title = stringResource(R.string.feature_note_impl_picker_title),
            note = stringResource(R.string.feature_note_impl_picker_note),
            models = DefaultModels.VERIFIED,
            selected = state.pickerDefault,
            defaultModel = state.pickerDefault,
            onPick = { model -> onIntent(NoteIntent.PickModel(model)) },
            onDismiss = { onIntent(NoteIntent.ClosePicker) },
        )
    }
}

@Composable
private fun StatusCard(status: NoteStatus, onIntent: (NoteIntent) -> Unit) {
    val colors = MaterialTheme.colorScheme
    when (status) {
        NoteStatus.Ready, NoteStatus.NoSpeech -> Unit
        NoteStatus.Processing -> MessageCard(
            text = stringResource(R.string.feature_note_impl_processing),
            containerColor = colors.secondaryContainer,
            showProgress = true,
        )
        NoteStatus.WaitingForNetwork -> MessageCard(
            text = stringResource(R.string.feature_note_impl_waiting_network),
            containerColor = colors.surfaceContainerHigh,
        )
        NoteStatus.WaitingForApiKey -> MessageCard(
            text = stringResource(R.string.feature_note_impl_no_api_key),
            containerColor = colors.tertiaryContainer,
            actionLabel = stringResource(R.string.feature_note_impl_add_api_key),
            onAction = { onIntent(NoteIntent.AddApiKey) },
        )
        is NoteStatus.WaitingForQuota -> MessageCard(
            text = status.model?.let { stringResource(R.string.feature_note_impl_waiting_quota, it) }
                ?: stringResource(R.string.feature_note_impl_waiting_quota_no_model),
            containerColor = colors.tertiaryContainer,
            actionLabel = stringResource(R.string.feature_note_impl_change_model),
            onAction = { onIntent(NoteIntent.OpenPicker(PickerFor.RetryWithModel)) },
        )
        is NoteStatus.Failed -> MessageCard(
            text = status.reason?.let { stringResource(R.string.feature_note_impl_failed, it) }
                ?: stringResource(R.string.feature_note_impl_failed_unknown),
            containerColor = colors.errorContainer,
            actionLabel = stringResource(R.string.feature_note_impl_try_again),
            onAction = { onIntent(NoteIntent.TryAgain) },
        )
    }
}

@Composable
private fun SummaryTab(state: NoteState, note: VoiceNote, onIntent: (NoteIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (state.regenerating == Regenerating.Summary) {
            ProgressLine(R.string.feature_note_impl_regenerating_summary)
        }
        when {
            state.status == NoteStatus.NoSpeech -> MessageCard(
                text = stringResource(R.string.feature_note_impl_no_speech),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
            note.summary != null -> SelectionContainer {
                Text(text = note.summary.orEmpty(), style = MaterialTheme.typography.bodyLarge)
            }
        }
        TextButton(
            onClick = { onIntent(NoteIntent.OpenPicker(PickerFor.RegenerateSummary)) },
            enabled = !note.transcript.isNullOrBlank() && state.regenerating == Regenerating.None,
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Text(stringResource(R.string.feature_note_impl_regenerate_summary), Modifier.padding(start = 8.dp))
        }
        ActionItemsSection(
            section = state.actionItemsSection,
            items = state.actionItems,
            canGenerate = !note.transcript.isNullOrBlank(),
            onGenerate = { onIntent(NoteIntent.GenerateActionItems) },
            onRegenerate = { onIntent(NoteIntent.OpenDialog(NoteDialog.ReplaceActionItems)) },
            onToggle = { onIntent(NoteIntent.ToggleActionItem(it.actionItemId, !it.done)) },
            modifier = Modifier.padding(top = 16.dp),
        )
    }
}

@Composable
private fun TranscriptionTab(state: NoteState, note: VoiceNote, onIntent: (NoteIntent) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onIntent(NoteIntent.CopyTranscript) },
                enabled = !note.transcript.isNullOrEmpty(),
            ) {
                Icon(Icons.Filled.ContentCopy, contentDescription = null)
                Text(stringResource(R.string.feature_note_impl_copy), Modifier.padding(start = 8.dp))
            }
            TextButton(
                onClick = { onIntent(NoteIntent.OpenPicker(PickerFor.RegenerateTranscription)) },
                enabled = state.audioState == AudioState.Available && state.regenerating == Regenerating.None,
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Text(stringResource(R.string.feature_note_impl_regenerate_transcription), Modifier.padding(start = 8.dp))
            }
        }
        if (state.regenerating == Regenerating.Transcription) {
            ProgressLine(R.string.feature_note_impl_regenerating_transcription)
        }
        SelectionContainer {
            Text(
                text = note.transcript.orEmpty(),
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.2f),
            )
        }
    }
}

@Composable
private fun ProgressLine(text: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        Text(stringResource(text), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun NoteDialogs(state: NoteState, onIntent: (NoteIntent) -> Unit) {
    val note = state.note ?: return
    when (state.dialog) {
        NoteDialog.Rename -> {
            var title by rememberSaveable { mutableStateOf(note.title) }
            AlertDialog(
                onDismissRequest = { onIntent(NoteIntent.DismissDialog) },
                title = { Text(stringResource(R.string.feature_note_impl_rename_title)) },
                text = {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.feature_note_impl_title_label)) },
                        isError = title.isBlank(),
                        supportingText = {
                            if (title.isBlank()) Text(stringResource(R.string.feature_note_impl_title_blank))
                        },
                        singleLine = true,
                    )
                },
                confirmButton = {
                    TextButton(onClick = { onIntent(NoteIntent.Rename(title)) }, enabled = title.isNotBlank()) {
                        Text(stringResource(R.string.feature_note_impl_save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { onIntent(NoteIntent.DismissDialog) }) {
                        Text(stringResource(R.string.feature_note_impl_cancel))
                    }
                },
            )
        }
        NoteDialog.ReplaceActionItems -> AlertDialog(
            onDismissRequest = { onIntent(NoteIntent.DismissDialog) },
            title = { Text(stringResource(R.string.feature_note_impl_replace_items_title)) },
            text = { Text(stringResource(R.string.feature_note_impl_replace_items_text)) },
            confirmButton = {
                TextButton(onClick = { onIntent(NoteIntent.ConfirmReplaceActionItems) }) {
                    Text(stringResource(R.string.feature_note_impl_replace))
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(NoteIntent.DismissDialog) }) {
                    Text(stringResource(R.string.feature_note_impl_cancel))
                }
            },
        )
        NoteDialog.Delete -> AlertDialog(
            onDismissRequest = { onIntent(NoteIntent.DismissDialog) },
            title = { Text(stringResource(R.string.feature_note_impl_delete_title, note.title)) },
            text = { Text(stringResource(R.string.feature_note_impl_delete_text)) },
            confirmButton = {
                TextButton(onClick = { onIntent(NoteIntent.Delete) }) {
                    Text(stringResource(R.string.feature_note_impl_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { onIntent(NoteIntent.DismissDialog) }) {
                    Text(stringResource(R.string.feature_note_impl_cancel))
                }
            },
        )
        null -> Unit
    }
}

/** The day of the recording: "Today", "Yesterday" or the date, e.g. "Mon, 6 Oct". */
@Composable
private fun VoiceNote.dayLabel(): String {
    val date = localDateTime().toLocalDate()
    val today = LocalDate.now()
    return when (date) {
        today -> stringResource(R.string.feature_note_impl_today)
        today.minusDays(1) -> stringResource(R.string.feature_note_impl_yesterday)
        else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
    }
}

/** The time of the recording on the 24-hour clock, e.g. "10:42". */
private fun VoiceNote.clockTime(): String = localDateTime().format(DateTimeFormatter.ofPattern("HH:mm"))

private fun VoiceNote.localDateTime() =
    Instant.ofEpochMilli(createdAt.toEpochMilliseconds()).atZone(ZoneId.systemDefault()).toLocalDateTime()
