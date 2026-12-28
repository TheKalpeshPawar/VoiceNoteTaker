package com.thekalpeshpawar.recap.feature.onboarding.impl

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.utils.ApiKeySaver
import com.thekalpeshpawar.recap.core.data.utils.KeySaveResult
import com.thekalpeshpawar.recap.core.ui.AI_STUDIO_KEY_URL
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus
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
import javax.inject.Inject

/** ViewModel of the onboarding screen: one [state], one entry point [onIntent], one-off [effects]. */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val apiKeySaver: ApiKeySaver,
) : ViewModel() {

    private val local = MutableStateFlow(OnboardingState())
    private val _effects = Channel<OnboardingEffect>(Channel.BUFFERED)

    /** One-off events for the screen, delivered once each. */
    val effects: Flow<OnboardingEffect> = _effects.receiveAsFlow()

    /** Current screen state; the models come from settings, so a pick is saved at once. */
    val state: StateFlow<OnboardingState> = combine(settingsRepository.settings, local) { settings, ui ->
        ui.copy(transcriptionModel = settings.transcriptionModel, summaryModel = settings.summaryModel)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OnboardingState())

    /** Handles one action from the screen. */
    fun onIntent(intent: OnboardingIntent) {
        when (intent) {
            is OnboardingIntent.KeyChanged -> local.update { it.copy(key = intent.key, keyStatus = KeyFieldStatus.NONE) }
            OnboardingIntent.CheckKey -> viewModelScope.launch { saveKey() }
            is OnboardingIntent.OpenPicker -> local.update { it.copy(picker = intent.purpose) }
            OnboardingIntent.ClosePicker -> local.update { it.copy(picker = null) }
            is OnboardingIntent.PickModel -> pickModel(intent.model)
            OnboardingIntent.OpenAiStudio -> _effects.trySend(OnboardingEffect.OpenUrl(AI_STUDIO_KEY_URL))
            OnboardingIntent.Skip -> viewModelScope.launch { finish() }
            OnboardingIntent.Done -> viewModelScope.launch {
                val pending = local.value.key.isNotBlank() && local.value.keyStatus == KeyFieldStatus.NONE
                if (pending && !saveKey()) return@launch
                finish()
            }
        }
    }

    /** Saves the typed key; returns false when Gemini rejected it or a check is already running. */
    private suspend fun saveKey(): Boolean {
        val current = local.value
        if (current.key.isBlank() || current.keyStatus == KeyFieldStatus.CHECKING) return false
        local.update { it.copy(keyStatus = KeyFieldStatus.CHECKING) }
        val status = when (apiKeySaver.save(current.key)) {
            KeySaveResult.SAVED -> KeyFieldStatus.VALID
            KeySaveResult.SAVED_UNCHECKED -> KeyFieldStatus.SAVED_UNCHECKED
            KeySaveResult.REJECTED -> KeyFieldStatus.REJECTED
        }
        local.update { it.copy(keyStatus = status) }
        return status != KeyFieldStatus.REJECTED
    }

    private fun pickModel(model: String) {
        val purpose = local.value.picker ?: return
        local.update { it.copy(picker = null) }
        viewModelScope.launch {
            when (purpose) {
                ModelPurpose.Transcription -> settingsRepository.setTranscriptionModel(model)
                ModelPurpose.Summary -> settingsRepository.setSummaryModel(model)
            }
        }
    }

    private suspend fun finish() {
        settingsRepository.setOnboardingCompleted()
        _effects.trySend(OnboardingEffect.Finished)
    }
}
