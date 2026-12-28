package com.thekalpeshpawar.recap.feature.voicenotes.impl.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.thekalpeshpawar.recap.core.common.navigation.RecapDeepLinks
import com.thekalpeshpawar.recap.feature.voicenotes.api.navigation.VoiceNotesRoute
import com.thekalpeshpawar.recap.feature.voicenotes.impl.VoiceNotesScreen

/**
 * Registers the main screen and its deep link `recap://app/voice-notes?tab=todo`; [todoTab] is the content of its
 * To-do tab.
 */
fun NavGraphBuilder.voiceNotesScreen(
    onOpenNote: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    todoTab: @Composable () -> Unit = {},
) {
    composable<VoiceNotesRoute>(
        deepLinks = listOf(navDeepLink<VoiceNotesRoute>(basePath = "${RecapDeepLinks.BASE_URL}/voice-notes")),
    ) {
        VoiceNotesScreen(onOpenNote = onOpenNote, onOpenSettings = onOpenSettings, todoTab = todoTab)
    }
}
