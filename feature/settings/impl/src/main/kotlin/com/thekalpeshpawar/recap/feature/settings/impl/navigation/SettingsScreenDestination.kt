package com.thekalpeshpawar.recap.feature.settings.impl.navigation

import androidx.annotation.RawRes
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

/** Registers the licences list, read from the raw resource [libraries] that the app's build generates. */
fun NavGraphBuilder.licencesScreen(@RawRes libraries: Int, onBack: () -> Unit) {
    composable<LicencesRoute> { LicencesScreen(libraries = libraries, onBack = onBack) }
}
