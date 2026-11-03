package com.thekalpeshpawar.recap.core.recording

import android.content.Context
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecordingController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    session: RecordingSession
) {

    val state: StateFlow<RecorderState> = session.state

    fun start(processingModel: String?) {
        val intent = RecordingService.intent(
            context,
            RecordingService.ACTION_START
        ).apply {
            putExtra(
                RecordingService.EXTRA_PROCESSING_MODEL, processingModel
            )
        }

        ContextCompat.startForegroundService(context, intent)
    }

    fun pauseResume() {
        val intent = RecordingService.intent(
            context,
            RecordingService.ACTION_PAUSE_RESUME
        )

        context.startService(intent)
    }

    fun stop() {
        val intent = RecordingService.intent(
            context,
            RecordingService.ACTION_STOP
        )

        context.startService(intent)
    }
}