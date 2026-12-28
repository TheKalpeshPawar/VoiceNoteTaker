package com.thekalpeshpawar.recap.feature.todo.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.recap.core.data.repository.ActionItemRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.ZoneId
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.toJavaInstant

/** ViewModel of the To-do tab: one [state], one entry point [onIntent], one-off [effects]. */
@HiltViewModel
class TodoViewModel @Inject constructor(
    private val actionItemRepository: ActionItemRepository,
    private val clock: Clock,
    private val zone: ZoneId,
) : ViewModel() {

    private val hiddenIds = MutableStateFlow<Set<String>>(emptySet())
    private val editingId = MutableStateFlow<String?>(null)
    private val _effects = Channel<TodoEffect>(Channel.BUFFERED)

    /** One-off events for the tab, delivered once each. */
    val effects: Flow<TodoEffect> = _effects.receiveAsFlow()

    /** Current tab state. */
    val state: StateFlow<TodoState> = combine(
        actionItemRepository.observeAllActionItems(),
        hiddenIds,
        editingId,
    ) { items, hidden, editing ->
        val today = clock.now().toJavaInstant().atZone(zone).toLocalDate()
        TodoState(
            isLoading = false,
            groups = groupTodos(items.filterNot { it.item.actionItemId in hidden }, today),
            editing = items.firstOrNull { it.item.actionItemId == editing },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodoState())

    /** Handles one action from the tab. */
    fun onIntent(intent: TodoIntent) {
        when (intent) {
            is TodoIntent.Toggle -> viewModelScope.launch { actionItemRepository.setDone(intent.id, intent.done) }
            is TodoIntent.OpenEdit -> editingId.value = intent.id
            TodoIntent.CloseEdit -> editingId.value = null
            is TodoIntent.SaveEdit -> saveEdit(intent)
            is TodoIntent.Delete -> {
                hiddenIds.update { it + intent.id }
                _effects.trySend(TodoEffect.ShowDeleted(intent.id))
            }
            is TodoIntent.Undo -> hiddenIds.update { it - intent.id }
            is TodoIntent.ConfirmDelete -> {
                if (intent.id in hiddenIds.value) {
                    viewModelScope.launch { actionItemRepository.deleteActionItem(intent.id) }
                }
            }
            is TodoIntent.OpenNote -> _effects.trySend(TodoEffect.NavigateToNote(intent.recordingId))
        }
    }

    private fun saveEdit(intent: TodoIntent.SaveEdit) {
        val id = editingId.value ?: return
        val task = intent.task.trim()
        if (task.isEmpty()) return
        editingId.value = null
        viewModelScope.launch { actionItemRepository.updateActionItem(id, task, intent.dueDate) }
    }
}
