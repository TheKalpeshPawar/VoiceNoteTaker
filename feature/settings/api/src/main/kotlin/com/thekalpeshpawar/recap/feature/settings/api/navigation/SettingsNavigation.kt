package com.thekalpeshpawar.recap.feature.settings.api.navigation

import androidx.navigation.NavController
import androidx.navigation.NavOptions
import kotlinx.serialization.Serializable

/** Route of the settings screen. */
@Serializable
object SettingsRoute

/** Opens the settings screen. */
fun NavController.navigateToSettings(navOptions: NavOptions? = null) = navigate(SettingsRoute, navOptions)
