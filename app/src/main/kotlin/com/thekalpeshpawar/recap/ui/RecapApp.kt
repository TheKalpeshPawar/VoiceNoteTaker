package com.thekalpeshpawar.recap.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.rememberNavController
import com.thekalpeshpawar.recap.navigation.RecapNavHost


@Composable
fun RecapApp(
) {
    val navController = rememberNavController()

    RecapNavHost(navController)
}