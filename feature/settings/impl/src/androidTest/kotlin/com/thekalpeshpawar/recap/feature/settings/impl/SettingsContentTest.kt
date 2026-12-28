package com.thekalpeshpawar.recap.feature.settings.impl

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class SettingsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sentIntents = mutableListOf<SettingsIntent>()

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private fun show(state: SettingsState) = composeRule.setContent {
        RecapTheme(darkTheme = false) { SettingsContent(state = state, onIntent = { sentIntents += it }, onBack = {}) }
    }

    @Test
    fun aStoredKeyShowsOnlyItsLastFourWithReplaceAndRemove() {
        show(SettingsState(keyState = ApiKeyState.Present("4f2c")))

        composeRule.onNodeWithText(string(R.string.feature_settings_impl_masked_key, "4f2c")).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_replace)).performClick()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_remove)).performClick()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_get_key)).performClick()

        assertEquals(
            listOf(SettingsIntent.OpenKeyEntry, SettingsIntent.OpenRemove, SettingsIntent.OpenAiStudio),
            sentIntents,
        )
    }

    @Test
    fun noKeyOffersAdd() {
        show(SettingsState(keyState = ApiKeyState.Absent))

        composeRule.onNodeWithText(string(R.string.feature_settings_impl_no_key)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_add)).performClick()

        assertEquals(listOf<SettingsIntent>(SettingsIntent.OpenKeyEntry), sentIntents)
    }

    @Test
    fun theKeyDialogSendsThePastedKeyAndShowsARejection() {
        show(SettingsState(keyState = ApiKeyState.Absent, dialog = SettingsDialog.KeyEntry, entryStatus = KeyFieldStatus.REJECTED))

        composeRule.onNodeWithText(string(com.thekalpeshpawar.recap.core.ui.R.string.core_ui_api_key_rejected)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_save)).assertIsNotEnabled()
        composeRule.onNode(hasSetTextAction()).performTextReplacement("AIzaKey1234")
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_save)).performClick()

        assertEquals(listOf<SettingsIntent>(SettingsIntent.SaveKey("AIzaKey1234")), sentIntents)
    }

    @Test
    fun removingAsksForConfirmation() {
        show(SettingsState(keyState = ApiKeyState.Present("4f2c"), dialog = SettingsDialog.ConfirmRemove))

        composeRule.onNodeWithText(string(R.string.feature_settings_impl_remove_title)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_cancel)).performClick()

        assertEquals(listOf<SettingsIntent>(SettingsIntent.DismissDialog), sentIntents)
    }
}
