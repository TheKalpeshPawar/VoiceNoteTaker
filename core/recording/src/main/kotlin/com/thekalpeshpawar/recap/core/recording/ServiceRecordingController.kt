package com.thekalpeshpawar.recap.core.recording

import android.content.Context
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** [RecordingController] that sends each command to [RecordingService]. */
@Singleton
class ServiceRecordingController @Inject constructor(
    @param:ApplicationContext private val context: Context,
    session: RecordingSession,
) : RecordingController {

    override val state: StateFlow<RecorderState> = session.state

    override fun start(processingModel: String?) {
        val intent = RecordingService.intent(context, RecordingService.ACTION_START).apply {
            putExtra(RecordingService.EXTRA_PROCESSING_MODEL, processingModel)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    override fun pauseResume() {
        context.startService(RecordingService.intent(context, RecordingService.ACTION_PAUSE_RESUME))
    }

    override fun stop() {
        context.startService(RecordingService.intent(context, RecordingService.ACTION_STOP))
    }
}
