package com.thekalpeshpawar.recap.core.notifications

import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationManagerCompat

const val PROCESSING_CHANNEL_ID = "core_thekalpeshpawar_recap_notification_channel_notes_processing"

fun createProcessingNotificationChannel(context: Context) {
    NotificationChannelCompat.Builder(
        PROCESSING_CHANNEL_ID,
        NotificationManagerCompat.IMPORTANCE_DEFAULT
    ).setName(
        context.getString(R.string.core_notifications_voice_note_processing_channel_name)
    ).build().also {
        NotificationManagerCompat.from(context)
            .createNotificationChannel(it)
    }
}
