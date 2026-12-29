package com.thekalpeshpawar.recap.feature.settings.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.utils.ApiKeySaver
import com.thekalpeshpawar.recap.core.data.utils.KeySaveResult
import com.thekalpeshpawar.recap.core.data.utils.TaskReminderScheduler
import com.thekalpeshpawar.recap.core.ui.AI_STUDIO_KEY_URL
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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
import javax.inject.Inject

/** ViewModel of the settings screen: one [state], one entry point [onIntent], one-off [effects]. */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val apiKeyRepository: ApiKeyRepository,
    private val apiKeySaver: ApiKeySaver,
    private val settingsRepository: SettingsRepository,
    private val taskReminderScheduler: TaskReminderScheduler,
) : ViewModel() {

    private val local = MutableStateFlow(SettingsState())
    private val _effects = Channel<SettingsEffect>(Channel.BUFFERED)

    /** One-off events for the screen, delivered once each. */
    val effects: Flow<SettingsEffect> = _effects.receiveAsFlow()

    /** Current screen state. */
    val state: StateFlow<SettingsState> =
        combine(apiKeyRepository.keyState, settingsRepository.settings, local) { key, settings, ui ->
            ui.copy(keyState = key, settings = settings)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsState())

    /** Handles one action from the screen. */
    fun onIntent(intent: SettingsIntent) {
        when (intent) {
            SettingsIntent.OpenKeyEntry -> local.update {
                it.copy(dialog = SettingsDialog.KeyEntry, entryStatus = KeyFieldStatus.NONE, savedUnchecked = false)
            }
            is SettingsIntent.SaveKey -> saveKey(intent.key)
            SettingsIntent.OpenRemove -> local.update { it.copy(dialog = SettingsDialog.ConfirmRemove) }
            SettingsIntent.ConfirmRemove -> {
                local.update { it.copy(dialog = null, savedUnchecked = false) }
                viewModelScope.launch { apiKeyRepository.removeKey() }
            }
            SettingsIntent.DismissDialog -> local.update { it.copy(dialog = null) }
            SettingsIntent.OpenAiStudio -> _effects.trySend(SettingsEffect.OpenUrl(AI_STUDIO_KEY_URL))
            is SettingsIntent.OpenPicker -> local.update { it.copy(picker = intent.purpose) }
            SettingsIntent.ClosePicker -> local.update { it.copy(picker = null) }
            is SettingsIntent.PickModel -> pickModel(intent.model)
            is SettingsIntent.SetTaskReminders -> save {
                settingsRepository.setTaskRemindersEnabled(intent.enabled)
                if (intent.enabled) taskReminderScheduler.schedule() else taskReminderScheduler.cancel()
            }
            is SettingsIntent.NotificationsChecked -> local.update { it.copy(notificationsBlocked = !intent.enabled) }
            SettingsIntent.OpenNotificationSettings -> _effects.trySend(SettingsEffect.OpenNotificationSettings)
            SettingsIntent.OpenRetries -> local.update { it.copy(dialog = SettingsDialog.Retries) }
            is SettingsIntent.PickRetryStrategy -> {
                local.update { it.copy(dialog = null) }
                save { settingsRepository.setRetryStrategy(intent.strategy) }
            }
            is SettingsIntent.PickTheme -> save { settingsRepository.setThemeMode(intent.mode) }
        }
    }

    private fun pickModel(model: String) {
        val purpose = local.value.picker ?: return
        val id = model.trim()
        local.update { it.copy(picker = null) }
        if (id.isEmpty()) return
        save {
            when (purpose) {
                ModelPurpose.Transcription -> settingsRepository.setTranscriptionModel(id)
                ModelPurpose.Summary -> settingsRepository.setSummaryModel(id)
            }
        }
    }

    private fun save(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _effects.send(SettingsEffect.SaveFailed)
            }
        }
    }

    private fun saveKey(key: String) {
        if (key.isBlank() || local.value.entryStatus == KeyFieldStatus.CHECKING) return
        local.update { it.copy(entryStatus = KeyFieldStatus.CHECKING) }
        viewModelScope.launch {
            when (apiKeySaver.save(key)) {
                KeySaveResult.SAVED -> local.update { it.copy(dialog = null, entryStatus = KeyFieldStatus.NONE) }
                KeySaveResult.SAVED_UNCHECKED -> local.update {
                    it.copy(dialog = null, entryStatus = KeyFieldStatus.NONE, savedUnchecked = true)
                }
                KeySaveResult.REJECTED -> local.update { it.copy(entryStatus = KeyFieldStatus.REJECTED) }
            }
        }
    }
}
