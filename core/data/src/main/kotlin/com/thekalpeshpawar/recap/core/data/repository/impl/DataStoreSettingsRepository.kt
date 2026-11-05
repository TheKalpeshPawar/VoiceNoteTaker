package com.thekalpeshpawar.recap.core.data.repository.impl

import androidx.datastore.core.DataStore
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.datastore.RecapPreferences
import com.thekalpeshpawar.recap.core.datastore.copy
import com.thekalpeshpawar.recap.core.model.AppSettings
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
        )
    }

    override suspend fun setTranscriptionModel(model: String) {
        dataStore.updateData { it.copy { transcriptionModel = model } }
    }

    override suspend fun setSummaryModel(model: String) {
        dataStore.updateData { it.copy { summaryModel = model } }
    }
}
