package com.thekalpeshpawar.recap.core.notifications.di

import com.thekalpeshpawar.recap.core.notifications.ProcessingNotifier
import com.thekalpeshpawar.recap.core.notifications.TaskReminderNotifications
import com.thekalpeshpawar.recap.core.notifications.TaskReminderNotifier
import com.thekalpeshpawar.recap.core.notifications.VoiceNoteProcessingNotifications
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {

    @Binds
    abstract fun bindProcessingNotifier(impl: VoiceNoteProcessingNotifications): ProcessingNotifier

    @Binds
    abstract fun bindTaskReminderNotifier(impl: TaskReminderNotifications): TaskReminderNotifier
}
