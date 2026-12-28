package com.thekalpeshpawar.recap.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.thekalpeshpawar.recap.feature.note.api.navigation.navigateToNote
import com.thekalpeshpawar.recap.feature.note.impl.navigation.noteScreen
import com.thekalpeshpawar.recap.feature.todo.impl.TodoTab
import com.thekalpeshpawar.recap.feature.voicenotes.api.navigation.VoiceNotesRoute
import com.thekalpeshpawar.recap.feature.voicenotes.impl.navigation.voiceNotesScreen

/** The app's navigation graph: the main screen and the note screen. */
@Composable
fun RecapNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = VoiceNotesRoute,
    ) {
        voiceNotesScreen(
            onOpenNote = navController::navigateToNote,
            todoTab = { TodoTab(onOpenNote = navController::navigateToNote) },
        )
        noteScreen(onBack = navController::popBackStack)
    }
}
