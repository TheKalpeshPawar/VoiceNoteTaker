package com.thekalpeshpawar.recap.feature.voicenotes.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.thekalpeshpawar.recap.feature.voicenotes.api.navigation.VoiceNotesRoute
import com.thekalpeshpawar.recap.feature.voicenotes.impl.VoiceNotesScreen

/** Registers the main screen; [onOpenNote] and [onOpenSettings] do nothing until those screens exist. */
fun NavGraphBuilder.voiceNotesScreen(
    onOpenNote: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    composable<VoiceNotesRoute> {
        VoiceNotesScreen(onOpenNote = onOpenNote, onOpenSettings = onOpenSettings)
    }
}
