package com.thekalpeshpawar.recap.core.recording

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class RecordingService: Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.thekalpeshpawar.recap.recording.START"
        const val ACTION_PAUSE_RESUME = "com.thekalpeshpawar.recap.recording.PAUSE_RESUME"
        const val ACTION_STOP = "com.thekalpeshpawar.recap.recording.STOP"
        const val EXTRA_PROCESSING_MODEL = "com.thekalpeshpawar.recap.recording.PROCESSING_MODEL"

        fun intent(context: Context, action: String) =
            Intent(context, RecordingService::class.java)
                .setAction(action)
    }
}