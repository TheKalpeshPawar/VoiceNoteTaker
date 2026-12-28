package com.thekalpeshpawar.recap.feature.note.impl

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.recap.core.common.dispatchers.Dispatcher
import com.thekalpeshpawar.recap.core.common.dispatchers.RecapDispatchers
import com.thekalpeshpawar.recap.core.data.repository.ActionItemRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.AudioStates
import com.thekalpeshpawar.recap.core.data.utils.NetworkMonitor
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.data.utils.VoiceNoteDeleter
import com.thekalpeshpawar.recap.core.model.ActionItem
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.VoiceNote
import com.thekalpeshpawar.recap.core.playback.PlaybackController
import com.thekalpeshpawar.recap.feature.note.api.navigation.NoteRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** ViewModel of the note screen: one [state], one entry point [onIntent], one-off [effects]. */
@HiltViewModel
class NoteViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    networkMonitor: NetworkMonitor,
    settingsRepository: SettingsRepository,
    private val voiceNoteRepository: VoiceNoteRepository,
    private val processingScheduler: ProcessingScheduler,
    private val playbackController: PlaybackController,
    private val voiceNoteDeleter: VoiceNoteDeleter,
    private val actionItemRepository: ActionItemRepository,
    @param:Dispatcher(RecapDispatchers.IO) ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    /** State that exists only on this screen. */
    private data class LocalUi(
        val tab: NoteTab = NoteTab.Summary,
        val picker: PickerFor? = null,
        val dialog: NoteDialog? = null,
    )

    private val recordingId: String = checkNotNull(savedStateHandle[NoteRoute::recordingId.name])
    private val localUi = MutableStateFlow(LocalUi())
    private val audioStates = AudioStates()

    private val _effects = Channel<NoteEffect>(Channel.BUFFERED)

    /** One-off events for the screen, delivered once each. */
    val effects: Flow<NoteEffect> = _effects.receiveAsFlow()

    private val noteWithAudio = voiceNoteRepository.observeVoiceCard(recordingId)
        .map { note -> note to audioStates.audioStateOf(note?.audioPath) }
        .flowOn(ioDispatcher)
        .combine(actionItemRepository.observeActionItems(recordingId)) { (note, audio), items ->
            NoteData(note, audio, items)
        }

    /** The note, whether its audio exists, and its action items. */
    private data class NoteData(
        val note: VoiceNote?,
        val audioState: AudioState,
        val actionItems: List<ActionItem>,
    )

    /** Current screen state. */
    val state: StateFlow<NoteState> = combine(
        noteWithAudio,
        networkMonitor.isOnline,
        playbackController.state,
        settingsRepository.settings,
        localUi,
    ) { (note, audioState, actionItems), isOnline, playback, settings, ui ->
        NoteState(
            isLoading = false,
            note = note,
            status = note?.let { noteStatus(it, isOnline) } ?: NoteStatus.Ready,
            regenerating = note?.let { regenerating(it) } ?: Regenerating.None,
            audioState = audioState,
            tab = ui.tab,
            playback = playback,
            picker = ui.picker,
            pickerDefault = when (ui.picker?.job(note)) {
                ProcessingJob.SUMMARY -> settings.summaryModel
                else -> note?.processingModel ?: settings.transcriptionModel
            },
            dialog = ui.dialog,
            actionItems = actionItems,
            actionItemsSection = note?.let { actionItemsSection(it, actionItems.size, isOnline) }
                ?: ActionItemsSection.NotRequested,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NoteState(),
    )

    /** Handles one action from the screen. */
    fun onIntent(intent: NoteIntent) {
        val note = state.value.note
        when (intent) {
            is NoteIntent.SelectTab -> localUi.update { it.copy(tab = intent.tab) }
            NoteIntent.TogglePlay -> togglePlay()
            is NoteIntent.Seek -> seek(intent.fraction)
            NoteIntent.CopyTranscript -> note?.transcript?.takeIf { it.isNotEmpty() }?.let {
                send(NoteEffect.CopyToClipboard(it))
            }
            is NoteIntent.OpenPicker -> localUi.update { it.copy(picker = intent.purpose) }
            NoteIntent.ClosePicker -> localUi.update { it.copy(picker = null) }
            is NoteIntent.PickModel -> {
                val purpose = localUi.value.picker ?: return
                localUi.update { it.copy(picker = null) }
                request(purpose.job(note), intent.model)
            }
            NoteIntent.TryAgain -> request(tryAgainJob(), requestModel = null)
            NoteIntent.AddApiKey -> send(NoteEffect.NavigateToSettings)
            is NoteIntent.OpenDialog -> localUi.update { it.copy(dialog = intent.dialog) }
            NoteIntent.DismissDialog -> localUi.update { it.copy(dialog = null) }
            is NoteIntent.Rename -> rename(intent.title)
            NoteIntent.Delete -> delete()
            NoteIntent.GenerateActionItems -> requestActionItems()
            NoteIntent.ConfirmReplaceActionItems -> {
                localUi.update { it.copy(dialog = null) }
                requestActionItems()
            }
            is NoteIntent.ToggleActionItem -> viewModelScope.launch {
                actionItemRepository.setDone(intent.id, intent.done)
            }
            NoteIntent.ShareAudio -> {
                val path = note?.audioPath ?: return
                if (state.value.audioState == AudioState.Available) send(NoteEffect.ShareAudio(path, note.title))
            }
        }
    }

    private fun togglePlay() {
        val playback = playbackController.state.value
        if (playback.recordingId == recordingId && playback.isPlaying) {
            playbackController.pause()
            return
        }
        val path = state.value.note?.audioPath
        if (path == null || !playbackController.playResume(recordingId, path)) send(NoteEffect.ShowPlayFailed)
    }

    private fun seek(fraction: Float) {
        val note = state.value.note ?: return
        val path = note.audioPath ?: return
        if (playbackController.state.value.recordingId != recordingId) {
            if (!playbackController.playResume(recordingId, path)) {
                send(NoteEffect.ShowPlayFailed)
                return
            }
        }
        val total = playbackController.state.value.duration ?: note.duration
        playbackController.seekTo((total.inWholeMilliseconds * fraction.coerceIn(0f, 1f)).toLong().milliseconds)
    }

    private fun tryAgainJob(): ProcessingJob {
        val note = state.value.note
        val hasTranscript = !note?.transcript.isNullOrBlank()
        return if (state.value.audioState == AudioState.Missing && hasTranscript) ProcessingJob.SUMMARY else ProcessingJob.FULL
    }

    private fun request(job: ProcessingJob, requestModel: String?) {
        viewModelScope.launch { processingScheduler.request(recordingId, job, requestModel) }
    }

    private fun requestActionItems() {
        if (state.value.note?.transcript.isNullOrBlank()) return
        viewModelScope.launch { processingScheduler.requestActionItems(recordingId) }
    }

    private fun rename(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        localUi.update { it.copy(dialog = null) }
        viewModelScope.launch { voiceNoteRepository.renameVoiceNote(recordingId, trimmed) }
    }

    private fun delete() {
        localUi.update { it.copy(dialog = null) }
        if (playbackController.state.value.recordingId == recordingId) playbackController.stop()
        viewModelScope.launch {
            voiceNoteDeleter.delete(recordingId)
            send(NoteEffect.NavigateBack)
        }
    }

    private fun send(effect: NoteEffect) {
        _effects.trySend(effect)
    }

    override fun onCleared() {
        if (playbackController.state.value.recordingId == recordingId) playbackController.stop()
    }
}
