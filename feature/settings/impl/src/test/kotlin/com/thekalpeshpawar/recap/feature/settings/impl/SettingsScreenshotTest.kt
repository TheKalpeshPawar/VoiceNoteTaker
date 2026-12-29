package com.thekalpeshpawar.recap.feature.settings.impl

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h1500dp-xxhdpi")
class SettingsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val settings = AppSettings(DefaultModels.TRANSCRIPTION, DefaultModels.SUMMARY)

    private val keySaved = SettingsState(keyState = ApiKeyState.Present("4f2c"), settings = settings)

    private fun show(state: SettingsState, darkTheme: Boolean = false) = composeRule.setContent {
        RecapTheme(darkTheme = darkTheme) {
            SettingsContent(state = state, versionName = "1.0.0", onIntent = {}, onBack = {}, onOpenLicences = {})
        }
    }

    @Test
    fun keySaved() {
        show(keySaved)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/settings.png")
    }

    @Test
    fun dark() {
        show(keySaved.copy(settings = settings.copy(themeMode = ThemeMode.DARK, summaryModel = "gemini-3.5-flash")), darkTheme = true)
        composeRule.onRoot().captureRoboImage("src/test/screenshots/settings_dark.png")
    }

    @Test
    fun noKeyAndNotificationsBlocked() {
        show(
            SettingsState(
                keyState = ApiKeyState.Absent,
                settings = settings.copy(taskRemindersEnabled = false),
                notificationsBlocked = true,
            ),
        )
        composeRule.onRoot().captureRoboImage("src/test/screenshots/settings_no_key_blocked.png")
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun retriesDialog() {
        show(keySaved.copy(settings = settings.copy(retryStrategy = RetryStrategy.LINEAR), dialog = SettingsDialog.Retries))
        composeRule.waitForIdle()
        captureScreenRoboImage("src/test/screenshots/settings_retries.png")
    }
}
