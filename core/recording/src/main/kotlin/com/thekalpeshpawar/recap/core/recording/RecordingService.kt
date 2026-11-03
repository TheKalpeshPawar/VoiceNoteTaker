package com.thekalpeshpawar.recap.core.recording

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import com.thekalpeshpawar.recap.core.notifications.RecordingNotifications
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration

@AndroidEntryPoint
class RecordingService: Service() {

    @Inject lateinit var session: RecordingSession
    @Inject lateinit var notifications: RecordingNotifications

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    companion object {
        const val MODULE_PACKAGE_NAME = BuildConfig.LIBRARY_PACKAGE_NAME
        const val ACTION_START = "$MODULE_PACKAGE_NAME.START"
        const val ACTION_PAUSE_RESUME = "$MODULE_PACKAGE_NAME.PAUSE_RESUME"
        const val ACTION_STOP = "$MODULE_PACKAGE_NAME.STOP"
        const val EXTRA_PROCESSING_MODEL = "$MODULE_PACKAGE_NAME.PROCESSING_MODEL"

        private const val TAG = "RecordingService"
        private const val OPEN_APP_REQUEST_CODE = 200
        private const val PAUSE_RESUME_REQUEST_CODE = 400
        private const val STOP_REQUEST_CODE = 444

        fun intent(context: Context, action: String) =
            Intent(context, RecordingService::class.java)
                .setAction(action)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            session.state.filter {
                it is RecorderState.Recording || it is RecorderState.Paused
            }.distinctUntilChangedBy { it is RecorderState.Paused }
                .collect { state ->
                    when (state) {
                        is RecorderState.Recording -> {
                            notifications.postOngoingRecordingNotification(
                                ongoingNotification(
                                    paused = false,
                                    elapsed = state.elapsed
                                )
                            )
                        }
                        is RecorderState.Paused -> {
                            notifications.postOngoingRecordingNotification(
                                ongoingNotification(
                                    paused = true,
                                    elapsed = state.elapsed
                                )
                            )
                        }
                        else -> {}
                    }
                }
        }

        scope.launch {
            session.outcomes.collect { recordingOutcome ->
                if (recordingOutcome == RecordingOutcome.SAVED_AT_LIMIT) {
                    notifications.postSavedAtLimitNotification(openAppPendingIntent())
                }

                ServiceCompat.stopForeground(this@RecordingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val model = intent.getStringExtra(EXTRA_PROCESSING_MODEL)

                try {
                    val notification = when (val state = session.state.value) {
                        is RecorderState.Paused -> {
                            ongoingNotification(
                                paused = true,
                                elapsed = state.elapsed
                            )
                        }
                        is RecorderState.Recording -> {
                            ongoingNotification(
                                paused = false,
                                elapsed = state.elapsed
                            )
                        }
                        else -> {
                            ongoingNotification(
                                paused = false,
                                elapsed = Duration.ZERO
                            )
                        }
                    }
                    ServiceCompat.startForeground(
                        this,
                        RecordingNotifications.ONGOING_NOTIFICATION_ID,
                        notification,
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                        } else {
                            0
                        },
                    )
                } catch (se: SecurityException) {
                    Log.e(TAG, se.message ?: "Mic permission not granted", se)
                    stopSelf()
                    return START_NOT_STICKY
                } catch (e: IllegalStateException) {
                    Log.e(TAG, e.message ?: "App might be in background", e)
                    stopSelf()
                    return START_NOT_STICKY
                }

                scope.launch {
                    session.start(model)
                }
            }
            ACTION_PAUSE_RESUME -> {
                if (
                    session.state.value is RecorderState.Idle ||
                    session.state.value is RecorderState.Failed
                ) {
                    stopSelf()
                } else {
                    scope.launch {
                        session.pauseResume()
                    }
                }
            }
            ACTION_STOP -> {
                if (
                    session.state.value is RecorderState.Idle ||
                    session.state.value is RecorderState.Failed
                ) {
                    stopSelf()
                } else {
                    scope.launch {
                        session.stop()
                    }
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

    private fun ongoingNotification(paused: Boolean, elapsed: Duration): Notification =
        notifications.createOngoingRecordingNotification(
            paused = paused,
            elapsed = elapsed,
            contentIntent = openAppPendingIntent(),
            pauseResumeIntent = pauseResumePendingIntent(),
            stopIntent = stopPendingIntent()
        )

    private fun openAppPendingIntent(): PendingIntent {
        val launchApp = requireNotNull(packageManager.getLaunchIntentForPackage(packageName)) {
            "No launch activity for $packageName"
        }
        return PendingIntent.getActivity(
            this,
            OPEN_APP_REQUEST_CODE,
            launchApp,
            PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun pauseResumePendingIntent(): PendingIntent = PendingIntent.getService(
        this,
        PAUSE_RESUME_REQUEST_CODE,
        intent(this, ACTION_PAUSE_RESUME),
        PendingIntent.FLAG_IMMUTABLE
    )

    private fun stopPendingIntent(): PendingIntent = PendingIntent.getService(
        this,
        STOP_REQUEST_CODE,
        intent(this, ACTION_STOP),
        PendingIntent.FLAG_IMMUTABLE
    )
}
