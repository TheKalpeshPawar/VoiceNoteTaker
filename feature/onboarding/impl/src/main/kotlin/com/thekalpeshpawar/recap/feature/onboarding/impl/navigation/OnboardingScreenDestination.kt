package com.thekalpeshpawar.recap.feature.onboarding.impl.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.thekalpeshpawar.recap.feature.onboarding.api.navigation.OnboardingRoute
import com.thekalpeshpawar.recap.feature.onboarding.impl.OnboardingScreen

/** Registers the onboarding screen; [onFinished] runs after Done or Skip. */
fun NavGraphBuilder.onboardingScreen(onFinished: () -> Unit) {
    composable<OnboardingRoute> { OnboardingScreen(onFinished = onFinished) }
}
