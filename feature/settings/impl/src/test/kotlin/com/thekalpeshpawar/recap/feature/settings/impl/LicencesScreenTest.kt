package com.thekalpeshpawar.recap.feature.settings.impl

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h914dp-xxhdpi")
class LicencesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun string(@StringRes id: Int): String =
        ApplicationProvider.getApplicationContext<Context>().getString(id)

    @Test
    fun showsRecapsLicenceAndTheProtocolBuffersNoticeFromTheShippedTexts() {
        var back = 0
        composeRule.setContent {
            RecapTheme(darkTheme = false) { LicencesScreen(onBack = { back++ }) }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/licences.png")

        composeRule.onNodeWithText(string(R.string.feature_settings_impl_recap_copyright)).assertIsDisplayed()
        composeRule.onNodeWithText("TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.feature_settings_impl_protobuf)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Copyright 2008 Google Inc.", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(R.string.feature_settings_impl_back)).performClick()

        assertEquals(1, back)
    }

    @Test
    fun reflowJoinsTheLinesOfAParagraphAndKeepsParagraphsApart() {
        val text = "  Apache License\n      Version 2.0\n\n   1. Definitions.\n\n      \"License\" shall mean\n      the terms.\n"

        assertEquals("Apache License Version 2.0\n\n1. Definitions.\n\n\"License\" shall mean the terms.", reflowLicence(text))
    }
}
