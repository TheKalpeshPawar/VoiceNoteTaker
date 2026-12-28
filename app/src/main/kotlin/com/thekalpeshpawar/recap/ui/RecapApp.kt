package com.thekalpeshpawar.recap.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.thekalpeshpawar.recap.StartViewModel
import com.thekalpeshpawar.recap.navigation.RecapNavHost

/** The app's root: the navigation graph, started from [startViewModel]'s decision. */
@Composable
fun RecapApp(startViewModel: StartViewModel) {
    val navController = rememberNavController()
    val start by startViewModel.start.collectAsStateWithLifecycle()
    RecapNavHost(navController = navController, start = start)
}
