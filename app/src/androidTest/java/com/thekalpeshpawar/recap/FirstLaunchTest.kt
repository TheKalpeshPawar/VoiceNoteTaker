package com.thekalpeshpawar.recap

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import com.thekalpeshpawar.recap.feature.onboarding.impl.R as OnboardingR
import com.thekalpeshpawar.recap.feature.voicenotes.impl.R as VoiceNotesR

/** The real app from a fresh install: splash, onboarding once, then the main screen; the To-do deep link. */
@RunWith(AndroidJUnit4::class)
class FirstLaunchTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun waitFor(text: String) = composeRule.waitUntil(10_000) {
        runCatching { composeRule.onNodeWithText(text).assertIsDisplayed() }.isSuccess
    }

    @Test
    fun onboardingShowsOnceThenTheMainScreenAndTheReminderLinkOpensToDo() {
        File(context.filesDir, "datastore/recap_preferences.pb").delete()
        val setUp = context.getString(OnboardingR.string.feature_onboarding_impl_title)
        val voiceNotes = context.getString(VoiceNotesR.string.feature_voicenotes_impl_tab_voice_notes)
        val todo = context.getString(VoiceNotesR.string.feature_voicenotes_impl_tab_todo)

        val first = ActivityScenario.launch(MainActivity::class.java)
        waitFor(setUp)
        composeRule.onNodeWithText(context.getString(OnboardingR.string.feature_onboarding_impl_skip)).performClick()
        waitFor(voiceNotes)
        Espresso.pressBackUnconditionally()
        composeRule.waitUntil(10_000) { first.state == Lifecycle.State.DESTROYED }
        assertEquals(Lifecycle.State.DESTROYED, first.state)

        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(voiceNotes)
            composeRule.onNodeWithText(voiceNotes).assertIsSelected()
            assertEquals(0, runCatching { composeRule.onNodeWithText(setUp).assertIsDisplayed() }.map { 1 }.getOrDefault(0))
        }

        val reminder = Intent(Intent.ACTION_VIEW, "recap://app/voice-notes?tab=todo".toUri()).setPackage(context.packageName)
        ActivityScenario.launch<MainActivity>(reminder).use {
            waitFor(todo)
            composeRule.onNodeWithText(todo).assertIsSelected()
        }
    }
}
