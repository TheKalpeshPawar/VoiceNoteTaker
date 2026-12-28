package com.thekalpeshpawar.recap.feature.voicenotes.impl.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.thekalpeshpawar.recap.feature.voicenotes.api.navigation.VoiceNotesRoute
import com.thekalpeshpawar.recap.feature.voicenotes.impl.VoiceNotesScreen

/** Registers the main screen; [todoTab] is the content of its To-do tab. */
fun NavGraphBuilder.voiceNotesScreen(
    onOpenNote: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    todoTab: @Composable () -> Unit = {},
) {
    composable<VoiceNotesRoute> {
        VoiceNotesScreen(onOpenNote = onOpenNote, onOpenSettings = onOpenSettings, todoTab = todoTab)
    }
}
