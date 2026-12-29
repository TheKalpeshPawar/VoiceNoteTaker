package com.thekalpeshpawar.recap.feature.settings.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.thekalpeshpawar.recap.feature.settings.api.navigation.LicencesRoute
import com.thekalpeshpawar.recap.feature.settings.api.navigation.SettingsRoute
import com.thekalpeshpawar.recap.feature.settings.impl.LicencesScreen
import com.thekalpeshpawar.recap.feature.settings.impl.SettingsScreen

/** Registers the settings screen, which shows [versionName] in its About section. */
fun NavGraphBuilder.settingsScreen(versionName: String, onBack: () -> Unit, onOpenLicences: () -> Unit) {
    composable<SettingsRoute> {
        SettingsScreen(versionName = versionName, onBack = onBack, onOpenLicences = onOpenLicences)
    }
}

/** Registers the open-source licences screen. */
fun NavGraphBuilder.licencesScreen(onBack: () -> Unit) {
    composable<LicencesRoute> { LicencesScreen(onBack = onBack) }
}
