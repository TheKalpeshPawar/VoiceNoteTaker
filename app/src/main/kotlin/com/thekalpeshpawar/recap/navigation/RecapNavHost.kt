package com.thekalpeshpawar.recap.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.thekalpeshpawar.recap.feature.voicenotes.api.navigation.VoiceNotesRoute
import com.thekalpeshpawar.recap.feature.voicenotes.impl.navigation.voiceNotesScreen


@Composable
fun RecapNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {

    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = VoiceNotesRoute,
    ) {

        voiceNotesScreen()

    }

}