package com.thekalpeshpawar.recap.core.notifications

/** Posts the daily reminder for tasks due today. */
interface TaskReminderNotifier {

    /** Posts that [count] tasks are due today, naming [firstTask]; does nothing when notifications are blocked. */
    fun tasksDue(count: Int, firstTask: String?)
}
