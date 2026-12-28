package com.thekalpeshpawar.recap.feature.settings.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.thekalpeshpawar.recap.feature.settings.api.navigation.SettingsRoute
import com.thekalpeshpawar.recap.feature.settings.impl.SettingsScreen

/** Registers the settings screen. */
fun NavGraphBuilder.settingsScreen(onBack: () -> Unit) {
    composable<SettingsRoute> { SettingsScreen(onBack = onBack) }
}
