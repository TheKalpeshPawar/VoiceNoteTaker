package com.thekalpeshpawar.recap

import android.app.Application
import com.thekalpeshpawar.recap.core.common.dispatchers.di.ApplicationScope
import com.thekalpeshpawar.recap.core.recording.RecordingRecovery
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Clock

@HiltAndroidApp
class RecapApplication : Application() {

    @Inject
    lateinit var recordingRecovery: RecordingRecovery

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    @Inject
    lateinit var clock: Clock

    override fun onCreate() {
        super.onCreate()

        val startedAt = clock.now()

        applicationScope.launch {
            recordingRecovery.recovery(startedAt)
        }
    }
}
