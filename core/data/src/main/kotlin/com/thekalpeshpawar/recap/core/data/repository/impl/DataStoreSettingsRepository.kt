package com.thekalpeshpawar.recap.core.data.repository.impl

import androidx.datastore.core.DataStore
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.datastore.RecapPreferences
import com.thekalpeshpawar.recap.core.datastore.copy
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * [SettingsRepository] backed by the [RecapPreferences] DataStore.
 */
class DataStoreSettingsRepository @Inject constructor(
    private val dataStore: DataStore<RecapPreferences>,
) : SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data.map { preferences ->
        AppSettings(
            transcriptionModel = preferences.transcriptionModel.ifEmpty { DefaultModels.TRANSCRIPTION },
            summaryModel = preferences.summaryModel.ifEmpty { DefaultModels.SUMMARY },
            retryStrategy = preferences.retryStrategy.toModel(),
            taskRemindersEnabled = !preferences.taskRemindersDisabled,
        )
    }

    override val onboardingCompleted: Flow<Boolean> = dataStore.data.map { it.onboardingCompleted }

    override suspend fun setOnboardingCompleted() {
        dataStore.updateData { it.copy { onboardingCompleted = true } }
    }

    override suspend fun setTaskRemindersEnabled(enabled: Boolean) {
        dataStore.updateData { it.copy { taskRemindersDisabled = !enabled } }
    }

    override suspend fun setTranscriptionModel(model: String) {
        dataStore.updateData { it.copy { transcriptionModel = model } }
    }

    override suspend fun setSummaryModel(model: String) {
        dataStore.updateData { it.copy { summaryModel = model } }
    }

    override suspend fun setRetryStrategy(strategy: RetryStrategy) {
        dataStore.updateData {
            it.copy {
                retryStrategy = strategy.toProto()
            }
        }
    }
}

private fun RetryStrategy.toProto(): RecapPreferences.RetryStrategyProto {
    return when (this) {
        RetryStrategy.OFF -> RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_OFF
        RetryStrategy.FIXED -> RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_FIXED
        RetryStrategy.LINEAR -> RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_LINEAR
        RetryStrategy.EXPONENTIAL -> RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_EXPONENTIAL
    }
}

private fun RecapPreferences.RetryStrategyProto.toModel(): RetryStrategy {
    return when (this) {
        RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_OFF -> RetryStrategy.OFF
        RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_FIXED -> RetryStrategy.FIXED
        RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_LINEAR -> RetryStrategy.LINEAR
        RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_EXPONENTIAL -> RetryStrategy.EXPONENTIAL
        RecapPreferences.RetryStrategyProto.RETRY_STRATEGY_UNSPECIFIED -> RetryStrategy.EXPONENTIAL
        RecapPreferences.RetryStrategyProto.UNRECOGNIZED -> RetryStrategy.EXPONENTIAL
    }
}
