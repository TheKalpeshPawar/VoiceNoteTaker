package com.thekalpeshpawar.recap

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.thekalpeshpawar.recap.core.common.dispatchers.di.ApplicationScope
import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.data.utils.TaskReminderScheduler
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.recording.RecordingRecovery
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Clock

@HiltAndroidApp
class RecapApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var recordingRecovery: RecordingRecovery

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    lateinit var clock: Clock

    @Inject
    lateinit var apiKeyRepository: ApiKeyRepository

    @Inject
    lateinit var processingScheduler: ProcessingScheduler

    @Inject
    lateinit var taskReminderScheduler: TaskReminderScheduler

    @Inject
    lateinit var settingsRepository: SettingsRepository

    override fun onCreate() {
        super.onCreate()

        val startedAt = clock.now()

        applicationScope.launch {
            recordingRecovery.recovery(startedAt)
        }

        applicationScope.launch {
            if (settingsRepository.settings.first().taskRemindersEnabled) taskReminderScheduler.schedule()
        }

        if (BuildConfig.DEBUG && BuildConfig.GEMINI_API_KEY.isNotBlank()) {
            applicationScope.launch {
                if (apiKeyRepository.keyState.first() == ApiKeyState.Absent) {
                    apiKeyRepository.saveKey(BuildConfig.GEMINI_API_KEY)
                }
                processingScheduler.resumeWaitingForKey()
            }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
