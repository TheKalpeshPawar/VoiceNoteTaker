package com.thekalpeshpawar.recap.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.thekalpeshpawar.recap.core.common.navigation.RecapDeepLinks
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Id of the notification channel for task reminders. */
const val TASK_REMINDER_CHANNEL_ID = "core_thekalpeshpawar_recap_notification_channel_task_reminders"

/** [TaskReminderNotifier] that posts one notification opening the To-do tab. */
class TaskReminderNotifications @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : TaskReminderNotifier {

    override fun tasksDue(count: Int, firstTask: String?) {
        NotificationChannelCompat.Builder(TASK_REMINDER_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.core_notifications_task_reminder_channel_name))
            .build()
            .also { NotificationManagerCompat.from(context).createNotificationChannel(it) }

        val notificationManager = NotificationManagerCompat.from(context)
        if (!notificationManager.areNotificationsEnabled()) return
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val openTodo = Intent(Intent.ACTION_VIEW, "${RecapDeepLinks.BASE_URL}/voice-notes?tab=todo".toUri())
            .setPackage(context.packageName)
        val notification = NotificationCompat.Builder(context, TASK_REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.core_notifications_ic_microphone)
            .setContentTitle(context.resources.getQuantityString(R.plurals.core_notifications_tasks_due, count, count))
            .setContentText(firstTask)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    TASK_REMINDER_NOTIFICATION_ID,
                    openTodo,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            )
            .setAutoCancel(true)
            .build()
        notificationManager.notify(TASK_REMINDER_NOTIFICATION_ID, notification)
    }

    private companion object {
        const val TASK_REMINDER_NOTIFICATION_ID = 9_000
    }
}
