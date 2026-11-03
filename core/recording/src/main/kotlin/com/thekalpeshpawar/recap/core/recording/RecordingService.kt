package com.thekalpeshpawar.recap.core.recording

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class RecordingService: Service() {

    @Inject lateinit var session: RecordingSession

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    companion object {
        const val ACTION_START = "com.thekalpeshpawar.recap.recording.START"
        const val ACTION_PAUSE_RESUME = "com.thekalpeshpawar.recap.recording.PAUSE_RESUME"
        const val ACTION_STOP = "com.thekalpeshpawar.recap.recording.STOP"
        const val EXTRA_PROCESSING_MODEL = "com.thekalpeshpawar.recap.recording.PROCESSING_MODEL"

        fun intent(context: Context, action: String) =
            Intent(context, RecordingService::class.java)
                .setAction(action)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val model = intent.getStringExtra(EXTRA_PROCESSING_MODEL)
                scope.launch {
                    session.start(model)
                }
            }
            ACTION_PAUSE_RESUME -> {
                scope.launch {
                    session.pauseResume()
                }
            }
            ACTION_STOP -> {
                scope.launch {
                    session.stop()
                }
            }
            else -> {}
        }

        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
