package com.thekalpeshpawar.recap.feature.onboarding.impl

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class OnboardingContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun enableAccessibilityChecks() = composeRule.enableAccessibilityChecks()

    private val sentIntents = mutableListOf<OnboardingIntent>()

    private fun string(@StringRes id: Int): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private val defaults = OnboardingState(transcriptionModel = "gemini-3.5-flash-lite", summaryModel = "gemini-3.8-flash")

    private fun show(state: OnboardingState) = composeRule.setContent {
        RecapTheme(darkTheme = false) { OnboardingContent(state = state, onIntent = { sentIntents += it }) }
    }

    @Test
    fun theStepsTheKeyAndBothModelsAreShown() {
        show(defaults)

        composeRule.onNodeWithText(string(R.string.feature_onboarding_impl_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_onboarding_impl_step_4)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_onboarding_impl_check)).assertIsNotEnabled()
        composeRule.onNodeWithText("gemini-3.5-flash-lite").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("gemini-3.8-flash").performScrollTo().performClick()

        assertEquals(listOf<OnboardingIntent>(OnboardingIntent.OpenPicker(ModelPurpose.Summary)), sentIntents)
    }

    @Test
    fun typingAndCheckingAKeySendsBoth() {
        show(defaults.copy(key = "AIzaKey1234"))

        composeRule.onNode(hasSetTextAction()).performTextReplacement("AIzaKey5678")
        composeRule.onNodeWithText(string(R.string.feature_onboarding_impl_check)).performClick()

        assertEquals(
            listOf(OnboardingIntent.KeyChanged("AIzaKey5678"), OnboardingIntent.CheckKey),
            sentIntents,
        )
    }

    @Test
    fun aWorkingKeySaysSo() {
        show(defaults.copy(key = "AIzaKey1234", keyStatus = KeyFieldStatus.VALID))

        composeRule.onNodeWithText(
            InstrumentationRegistry.getInstrumentation().targetContext
                .getString(com.thekalpeshpawar.recap.core.ui.R.string.core_ui_api_key_valid),
        ).assertIsDisplayed()
    }

    @Test
    fun skipAndDoneAreSent() {
        show(defaults)

        composeRule.onNodeWithText(string(R.string.feature_onboarding_impl_skip)).performClick()
        composeRule.onNodeWithText(string(R.string.feature_onboarding_impl_done)).performClick()

        assertEquals(listOf(OnboardingIntent.Skip, OnboardingIntent.Done), sentIntents)
    }
}
