package com.thekalpeshpawar.recap.feature.note.impl

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.thekalpeshpawar.recap.core.designsystem.theme.RecapTheme
import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.WaitingReason
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.TimeZone
import kotlin.time.Instant

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w411dp-h914dp-xxhdpi")
class NoteScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun fixTimeZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"))
    }

    private fun note(vararg changes: (com.thekalpeshpawar.recap.core.model.VoiceNote) -> com.thekalpeshpawar.recap.core.model.VoiceNote) =
        changes.fold(testNote(audioPath = "/a.m4a").copy(createdAt = Instant.parse("2026-10-13T05:12:00Z"))) { n, f -> f(n) }

    private fun capture(name: String, state: NoteState) {
        composeRule.setContent {
            RecapTheme(darkTheme = false) {
                NoteContent(state = state, onIntent = {}, onBack = {})
            }
        }
        composeRule.onRoot().captureRoboImage("src/test/screenshots/$name.png")
    }

    @Test
    fun readyNote() = capture(
        "ready",
        NoteState(isLoading = false, note = note(), audioState = AudioState.Available),
    )

    @Test
    fun audioMissing() = capture(
        "audio_missing",
        NoteState(isLoading = false, note = note(), audioState = AudioState.Missing),
    )

    @Test
    fun failed() = capture(
        "failed",
        NoteState(
            isLoading = false,
            note = note({ it.copy(processingStatus = ProcessingStatus.FAILED, failureReason = "the model returned an error") }),
            status = NoteStatus.Failed("the model returned an error"),
            audioState = AudioState.Available,
        ),
    )

    @Test
    fun waitingForQuota() = capture(
        "waiting_quota",
        NoteState(
            isLoading = false,
            note = note({ it.copy(processingStatus = ProcessingStatus.PENDING, waitingReason = WaitingReason.RATE_LIMITED) }),
            status = NoteStatus.WaitingForQuota("gemini-3.5-flash-lite"),
            audioState = AudioState.Available,
        ),
    )

    @Test
    fun actionItems() = capture(
        "action_items",
        NoteState(
            isLoading = false,
            note = note({ it.copy(actionItemStatus = com.thekalpeshpawar.recap.core.model.ActionItemStatus.READY) }),
            audioState = AudioState.Available,
            actionItems = listOf(
                testActionItem("x", "Send the sprint summary to the team"),
                testActionItem("y", "Finish the login screen", done = true),
            ),
            actionItemsSection = ActionItemsSection.Ready,
        ),
    )
}
