package com.thekalpeshpawar.recap.feature.voicenotes.api.navigation

import androidx.navigation.NavController
import androidx.navigation.NavOptions
import kotlinx.serialization.Serializable

/**
 * Route of the main screen.
 *
 * @property tab the tab to open, [TAB_TODO] for To-do; null opens Voice notes.
 */
@Serializable
data class VoiceNotesRoute(val tab: String? = null) {
    companion object {
        /** Value of [tab] that opens the To-do tab. */
        const val TAB_TODO = "todo"
    }
}

fun NavController.navigateToVoiceNotes(
    navOptions: NavOptions? = null
) {
    navigate(
        route = VoiceNotesRoute(),
        navOptions = navOptions
    )
}
