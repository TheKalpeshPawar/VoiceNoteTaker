package com.thekalpeshpawar.recap.core.notifications

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.time.Duration


class RecordingNotifications @Inject constructor(
    @param:ApplicationContext private val context: Context
) {

    companion object {
        const val ONGOING_NOTIFICATION_ID = 1
        const val SAVED_AT_LIMIT_NOTIFICATION_ID = 2
    }

    fun postOngoingRecordingNotification(notification: Notification) {
        val notificationManager = NotificationManagerCompat.from(context)

        if (!notificationManager.areNotificationsEnabled()) return

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        notificationManager.notify(
            ONGOING_NOTIFICATION_ID,
            notification
        )
    }

    fun createOngoingRecordingNotification(
        paused: Boolean,
        elapsed: Duration,
        contentIntent: PendingIntent,
        pauseResumeIntent: PendingIntent,
        stopIntent: PendingIntent
    ): Notification {
        createRecordingNotificationChannel(context)

        val builder = NotificationCompat.Builder(
            context,
            RECORDING_CHANNEL_ID
        ).setSmallIcon(R.drawable.core_notifications_ic_microphone)
            .setContentTitle(
                context.getString(
                    if (paused) R.string.core_notifications_paused_title
                    else R.string.core_notifications_recording_title
                )
            )
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(
                0,
                context.getString(
                    if (paused) R.string.core_notifications_action_resume
                    else R.string.core_notifications_action_pause
                ),
                pauseResumeIntent
            )
            .addAction(
                0,
                context.getString(
                    R.string.core_notifications_action_stop
                ),
                stopIntent
            )

        if (paused) {
            builder.setUsesChronometer(false)
                .setShowWhen(false)
                .setContentText(elapsed.toTimerText())
        } else {
            builder.setUsesChronometer(true)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis() - elapsed.inWholeMilliseconds)
        }

        return builder.build()
    }

    fun postSavedAtLimitNotification(contentIntent: PendingIntent) {
        createRecordingNotificationChannel(context)

        val notificationManager = NotificationManagerCompat.from(context)

        if (!notificationManager.areNotificationsEnabled()) return

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val notification = NotificationCompat.Builder(context, RECORDING_CHANNEL_ID)
            .setSmallIcon(R.drawable.core_notifications_ic_microphone)
            .setContentTitle(context.getString(R.string.core_notifications_saved_at_limit))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(
            SAVED_AT_LIMIT_NOTIFICATION_ID,
            notification
        )
    }

    private fun Duration.toTimerText(): String {
        return this.toComponents { minutes, seconds, _ ->
            "%02d:%02d".format(minutes, seconds)
        }
    }
}
