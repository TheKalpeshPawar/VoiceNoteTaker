package com.thekalpeshpawar.recap.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class VoiceNoteProcessingNotifications @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ProcessingNotifier {

    private val packageName = context.packageName
    private val packageManager = context.packageManager

    override fun notesReady(recordingId: String, title: String) {
        postNotification(
            recordingId,
            R.string.core_notifications_notes_ready,
            title
        )
    }

    override fun processingFailed(recordingId: String, title: String) {
        postNotification(
            recordingId,
            R.string.core_notifications_processing_failed,
            title
        )
    }

    private fun postNotification(
        recordingId: String,
        @StringRes headline: Int,
        text: String
    ) {
        createProcessingNotificationChannel(context)

        val notificationManager = NotificationManagerCompat.from(context)

        if (!notificationManager.areNotificationsEnabled()) return

        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val notificationId = recordingId.hashCode()

        val notification = NotificationCompat.Builder(context, PROCESSING_CHANNEL_ID)
            .setSmallIcon(R.drawable.core_notifications_ic_microphone)
            .setContentTitle(context.getString(headline))
            .setContentText(text)
            .setContentIntent(openAppPendingIntent(notificationId))
            .setAutoCancel(true)
            .build()

        notificationManager.notify(notificationId, notification)
    }

    private fun openAppPendingIntent(requestCode: Int): PendingIntent {
        val launchApp = requireNotNull(packageManager.getLaunchIntentForPackage(packageName)) {
            "No launch activity for $packageName"
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            launchApp,
            PendingIntent.FLAG_IMMUTABLE
        )
    }
}
