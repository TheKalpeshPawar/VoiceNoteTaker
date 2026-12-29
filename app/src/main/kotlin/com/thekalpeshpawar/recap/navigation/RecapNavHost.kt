package com.thekalpeshpawar.recap.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import com.thekalpeshpawar.recap.BuildConfig
import com.thekalpeshpawar.recap.R
import com.thekalpeshpawar.recap.StartDestination
import com.thekalpeshpawar.recap.feature.note.api.navigation.navigateToNote
import com.thekalpeshpawar.recap.feature.note.impl.navigation.noteScreen
import com.thekalpeshpawar.recap.feature.onboarding.api.navigation.OnboardingRoute
import com.thekalpeshpawar.recap.feature.onboarding.impl.navigation.onboardingScreen
import com.thekalpeshpawar.recap.feature.settings.api.navigation.navigateToLicences
import com.thekalpeshpawar.recap.feature.settings.api.navigation.navigateToSettings
import com.thekalpeshpawar.recap.feature.settings.impl.navigation.licencesScreen
import com.thekalpeshpawar.recap.feature.settings.impl.navigation.settingsScreen
import com.thekalpeshpawar.recap.feature.todo.impl.TodoTab
import com.thekalpeshpawar.recap.feature.voicenotes.api.navigation.VoiceNotesRoute
import com.thekalpeshpawar.recap.feature.voicenotes.impl.navigation.voiceNotesScreen
import kotlinx.serialization.Serializable

/** Graph of the destinations shown before the main screen: the splash destination and onboarding. */
@Serializable
object EntryGraph

/** Destination that waits for the start decision and then leaves for onboarding or the main screen. */
@Serializable
object SplashRoute

/** The app's navigation graph: the entry graph, the main screen, the note screen, settings and the licences list. */
@Composable
fun RecapNavHost(
    navController: NavHostController,
    start: StartDestination,
    modifier: Modifier = Modifier,
) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = EntryGraph,
    ) {
        navigation<EntryGraph>(startDestination = SplashRoute) {
            composable<SplashRoute> {
                LaunchedEffect(start) {
                    when (start) {
                        StartDestination.Loading -> Unit
                        StartDestination.Onboarding -> navController.navigate(OnboardingRoute) {
                            popUpTo<SplashRoute> { inclusive = true }
                        }
                        StartDestination.Main -> navController.leaveEntryGraph()
                    }
                }
            }
            onboardingScreen(onFinished = { navController.leaveEntryGraph() })
        }
        voiceNotesScreen(
            onOpenNote = navController::navigateToNote,
            onOpenSettings = { navController.navigateToSettings() },
            todoTab = { TodoTab(onOpenNote = navController::navigateToNote) },
        )
        noteScreen(onBack = navController::popBackStack, onOpenSettings = { navController.navigateToSettings() })
        settingsScreen(
            versionName = BuildConfig.VERSION_NAME,
            onBack = navController::popBackStack,
            onOpenLicences = { navController.navigateToLicences() },
        )
        licencesScreen(libraries = R.raw.aboutlibraries, onBack = navController::popBackStack)
    }
}

/** Opens the main screen and removes the entry graph, so Back never returns to it. */
private fun NavController.leaveEntryGraph() = navigate(VoiceNotesRoute()) {
    popUpTo<EntryGraph> { inclusive = true }
}
