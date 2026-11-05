package com.thekalpeshpawar.recap.core.notifications

import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat

const val RECORDING_CHANNEL_ID = "core_thekalpeshpawar_recap_notification_channel_voice_recording"

fun createRecordingNotificationChannel(
    context: Context
) {
    val channel = NotificationChannelCompat.Builder(
        RECORDING_CHANNEL_ID,
        NotificationManagerCompat.IMPORTANCE_LOW
    ).setName(
        context.resources.getString(R.string.core_notifications_recording_channel_name)
    ).build()
    NotificationManagerCompat.from(context)
        .createNotificationChannel(channel)
}
