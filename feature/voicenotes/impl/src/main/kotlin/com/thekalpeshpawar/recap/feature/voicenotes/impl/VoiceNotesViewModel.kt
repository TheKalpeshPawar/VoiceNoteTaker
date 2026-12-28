package com.thekalpeshpawar.recap.feature.voicenotes.impl

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.recap.feature.voicenotes.api.navigation.VoiceNotesRoute
import com.thekalpeshpawar.recap.core.common.dispatchers.Dispatcher
import com.thekalpeshpawar.recap.core.common.dispatchers.RecapDispatchers
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.repository.VoiceNoteRepository
import com.thekalpeshpawar.recap.core.data.utils.AudioStates
import com.thekalpeshpawar.recap.core.data.utils.NetworkMonitor
import com.thekalpeshpawar.recap.core.data.utils.VoiceNoteDeleter
import com.thekalpeshpawar.recap.core.playback.PlaybackController
import com.thekalpeshpawar.recap.core.recording.RecordingController
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject
import kotlin.time.Clock

/** ViewModel of the main screen: one [state], one entry point [onIntent], one-off [effects]. */
@HiltViewModel
class VoiceNotesViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val recordingController: RecordingController,
    private val playbackController: PlaybackController,
    private val voiceNoteDeleter: VoiceNoteDeleter,
    voiceNoteRepository: VoiceNoteRepository,
    networkMonitor: NetworkMonitor,
    settingsRepository: SettingsRepository,
    clock: Clock,
    @param:Dispatcher(RecapDispatchers.IO) ioDispatcher: CoroutineDispatcher,
) : ViewModel() {

    /**
     * State that exists only on this screen.
     *
     * @property chosenModel the model picked for the next recording; null means the default.
     * @property hiddenCards cards swiped away and not shown, waiting for or past their delete.
     * @property undoableDeletion the card the open "Note deleted" snackbar can still bring back.
     */
    private data class LocalUi(
        val tab: VoiceNotesTab = VoiceNotesTab.VoiceNotes,
        val chosenModel: String? = null,
        val isModelPickerOpen: Boolean = false,
        val hiddenCards: Set<String> = emptySet(),
        val undoableDeletion: String? = null,
    )

    private val localUi = MutableStateFlow(
        LocalUi(
            tab = if (savedStateHandle.get<String>(VoiceNotesRoute::tab.name) == VoiceNotesRoute.TAB_TODO) {
                VoiceNotesTab.Todo
            } else {
                VoiceNotesTab.VoiceNotes
            },
        ),
    )
    private val zone = ZoneId.systemDefault()
    private val audioStates = AudioStates()

    private val _effects = Channel<VoiceNotesEffect>(Channel.BUFFERED)

    /** One-off events for the screen, delivered once each. */
    val effects: Flow<VoiceNotesEffect> = _effects.receiveAsFlow()

    private val groups: Flow<List<VoiceNoteGroup>> = combine(
        voiceNoteRepository.observeCards(),
        networkMonitor.isOnline,
    ) { cards, isOnline ->
        val today = java.time.Instant.ofEpochMilli(clock.now().toEpochMilliseconds()).atZone(zone).toLocalDate()
        groupVoiceNotes(cards, isOnline, today, zone, audioStates::audioStateOf)
    }.flowOn(ioDispatcher)

    /** Current screen state. */
    val state: StateFlow<VoiceNotesState> = combine(
        groups,
        recordingController.state,
        playbackController.state,
        settingsRepository.settings,
        localUi,
    ) { groups, recorder, playback, settings, ui ->
        VoiceNotesState(
            tab = ui.tab,
            isLoading = false,
            groups = groups.withoutCards(ui.hiddenCards),
            recorder = recorder,
            recordModel = ui.chosenModel ?: settings.transcriptionModel,
            defaultModel = settings.transcriptionModel,
            playback = playback,
            isModelPickerOpen = ui.isModelPickerOpen,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VoiceNotesState(recorder = recordingController.state.value),
    )

    /** Handles one action from the screen. */
    fun onIntent(intent: VoiceNotesIntent) {
        when (intent) {
            is VoiceNotesIntent.SelectTab -> localUi.update { it.copy(tab = intent.tab) }
            VoiceNotesIntent.StartRecording -> {
                recordingController.start(localUi.value.chosenModel)
                localUi.update { it.copy(chosenModel = null) }
            }
            VoiceNotesIntent.PauseResumeRecording -> recordingController.pauseResume()
            VoiceNotesIntent.StopRecording -> recordingController.stop()
            VoiceNotesIntent.OpenModelPicker -> localUi.update { it.copy(isModelPickerOpen = true) }
            VoiceNotesIntent.CloseModelPicker -> localUi.update { it.copy(isModelPickerOpen = false) }
            is VoiceNotesIntent.PickModel -> localUi.update {
                it.copy(chosenModel = intent.model, isModelPickerOpen = false)
            }
            is VoiceNotesIntent.TogglePlay -> togglePlay(intent.recordingId)
            is VoiceNotesIntent.OpenNote -> send(VoiceNotesEffect.NavigateToNote(intent.recordingId))
            VoiceNotesIntent.OpenSettings -> send(VoiceNotesEffect.NavigateToSettings)
            is VoiceNotesIntent.SwipeDelete -> swipeDelete(intent.recordingId)
            VoiceNotesIntent.UndoDelete -> undoDelete()
            is VoiceNotesIntent.ConfirmDelete -> confirmDelete(intent.recordingId)
        }
    }

    private fun togglePlay(recordingId: String) {
        val playback = playbackController.state.value
        if (playback.recordingId == recordingId && playback.isPlaying) {
            playbackController.pause()
            return
        }
        val path = state.value.groups
            .flatMap { it.items }
            .firstOrNull { it.card.recordingId == recordingId }
            ?.card
            ?.audioPath
        if (path == null || !playbackController.playResume(recordingId, path)) {
            send(VoiceNotesEffect.ShowPlayFailed)
        }
    }

    private fun swipeDelete(recordingId: String) {
        if (recordingId in localUi.value.hiddenCards) return
        localUi.value.undoableDeletion?.let { confirmDelete(it) }
        if (playbackController.state.value.recordingId == recordingId) playbackController.stop()
        localUi.update { it.copy(hiddenCards = it.hiddenCards + recordingId, undoableDeletion = recordingId) }
        send(VoiceNotesEffect.ShowNoteDeleted(recordingId))
    }

    private fun undoDelete() {
        localUi.update { ui ->
            val recordingId = ui.undoableDeletion ?: return@update ui
            ui.copy(hiddenCards = ui.hiddenCards - recordingId, undoableDeletion = null)
        }
    }

    private fun confirmDelete(recordingId: String) {
        if (localUi.value.undoableDeletion != recordingId) return
        localUi.update { it.copy(undoableDeletion = null) }
        viewModelScope.launch { voiceNoteDeleter.delete(recordingId) }
    }

    private fun send(effect: VoiceNotesEffect) {
        _effects.trySend(effect)
    }

    override fun onCleared() {
        playbackController.stop()
    }
}

/** These groups without the cards in [recordingIds]; a group left empty is dropped. */
private fun List<VoiceNoteGroup>.withoutCards(recordingIds: Set<String>): List<VoiceNoteGroup> =
    if (recordingIds.isEmpty()) {
        this
    } else {
        mapNotNull { group ->
            group.copy(items = group.items.filterNot { it.card.recordingId in recordingIds })
                .takeIf { it.items.isNotEmpty() }
        }
    }
