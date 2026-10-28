package com.thekalpeshpawar.recap.feature.voicenotes.api.navigation

import androidx.navigation.NavController
import androidx.navigation.NavOptions
import kotlinx.serialization.Serializable


@Serializable
object VoiceNotesRoute

fun NavController.navigateToVoiceNotes(
    navOptions: NavOptions? = null
) {
    navigate(
        route = VoiceNotesRoute,
        navOptions = navOptions
    )
}