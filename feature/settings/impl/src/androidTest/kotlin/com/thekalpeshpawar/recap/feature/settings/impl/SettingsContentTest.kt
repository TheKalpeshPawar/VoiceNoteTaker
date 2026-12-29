package com.thekalpeshpawar.recap.feature.settings.impl

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.ThemeMode
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class SettingsContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun enableAccessibilityChecks() = composeRule.enableAccessibilityChecks()

    private val sentIntents = mutableListOf<SettingsIntent>()

    private fun string(@StringRes id: Int, vararg args: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *args)

    private var licencesOpened = 0

    private val settings = AppSettings(DefaultModels.TRANSCRIPTION, DefaultModels.SUMMARY)

    private fun show(state: SettingsState) = composeRule.setContent {
        RecapTheme(darkTheme = false) {
            SettingsContent(
                state = state,
                versionName = "1.0.0",
                onIntent = { sentIntents += it },
                onBack = {},
                onOpenLicences = { licencesOpened++ },
            )
        }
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

    @Test
    fun theModelRowsShowTheDefaultsAndOpenTheirPickers() {
        show(SettingsState(keyState = ApiKeyState.Absent, settings = settings.copy(summaryModel = "gemini-custom-1")))

        composeRule.onNodeWithText(string(R.string.feature_settings_impl_model_default, DefaultModels.TRANSCRIPTION))
            .assertIsDisplayed().performClick()
        composeRule.onNodeWithText("gemini-custom-1").performClick()

        assertEquals(
            listOf<SettingsIntent>(
                SettingsIntent.OpenPicker(ModelPurpose.Transcription),
                SettingsIntent.OpenPicker(ModelPurpose.Summary),
            ),
            sentIntents,
        )
    }

    @Test
    fun theReminderSwitchSendsTheNewValueAndBlockedNotificationsOfferOpenSettings() {
        show(
            SettingsState(
                keyState = ApiKeyState.Absent,
                settings = settings.copy(taskRemindersEnabled = false),
                notificationsBlocked = true,
            ),
        )

        composeRule.onNodeWithText(string(R.string.feature_settings_impl_task_reminders)).performScrollTo().performClick()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_notifications_blocked)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_open_settings)).performClick()

        assertEquals(
            listOf(SettingsIntent.SetTaskReminders(true), SettingsIntent.OpenNotificationSettings),
            sentIntents,
        )
    }

    @Test
    fun theRetriesDialogMarksTheChosenStrategyAndSendsThePick() {
        show(
            SettingsState(
                keyState = ApiKeyState.Absent,
                settings = settings.copy(retryStrategy = RetryStrategy.FIXED),
                dialog = SettingsDialog.Retries,
            ),
        )

        composeRule.onNodeWithText(string(R.string.feature_settings_impl_retry_fixed_description)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_retry_linear)).performClick()

        assertEquals(listOf<SettingsIntent>(SettingsIntent.PickRetryStrategy(RetryStrategy.LINEAR)), sentIntents)
    }

    @Test
    fun theThemeButtonsShowTheChoiceAndAboutShowsTheVersionAndLicences() {
        show(SettingsState(keyState = ApiKeyState.Absent, settings = settings.copy(themeMode = ThemeMode.DARK)))

        composeRule.onNodeWithText(string(R.string.feature_settings_impl_theme_dark)).performScrollTo().assertIsSelected()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_theme_light)).performClick()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_version, "1.0.0")).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_licences)).performScrollTo().performClick()

        assertEquals(listOf<SettingsIntent>(SettingsIntent.PickTheme(ThemeMode.LIGHT)), sentIntents)
        assertEquals(1, licencesOpened)
    }
}
