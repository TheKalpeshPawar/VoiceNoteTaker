package com.thekalpeshpawar.recap.feature.note.api.navigation

import androidx.navigation.NavController
import androidx.navigation.NavOptions
import kotlinx.serialization.Serializable

/** Route of the note screen for one recording, e.g. `NoteRoute("4f2c…")`. */
@Serializable
data class NoteRoute(val recordingId: String)

/** Opens the note of [recordingId]. */
fun NavController.navigateToNote(recordingId: String, navOptions: NavOptions? = null) {
    navigate(route = NoteRoute(recordingId), navOptions = navOptions)
}
