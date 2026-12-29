package com.thekalpeshpawar.recap.feature.settings.impl

import com.thekalpeshpawar.recap.core.data.DefaultModels
import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.utils.ApiKeyChecker
import com.thekalpeshpawar.recap.core.data.utils.ApiKeySaver
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.data.utils.TaskReminderScheduler
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.KeyCheck
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.ThemeMode
import com.thekalpeshpawar.recap.core.ui.AI_STUDIO_KEY_URL
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import java.io.IOException
import kotlin.time.Duration

/** Key storage that shows the last four characters of the saved key. */
class FakeKeys : ApiKeyRepository {
    var saved: String? = null
    override val keyState = MutableStateFlow<ApiKeyState>(ApiKeyState.Absent)
    override suspend fun currentKey() = saved
    override suspend fun saveKey(key: String) {
        saved = key
        keyState.value = ApiKeyState.Present(key.takeLast(4))
    }
    override suspend fun removeKey() {
        saved = null
        keyState.value = ApiKeyState.Absent
    }
}

/** Key check that answers [answer]. */
class FakeChecker(var answer: KeyCheck = KeyCheck.VALID) : ApiKeyChecker {
    override suspend fun check(key: String) = answer
}

/** Scheduler that counts restarts of waiting work. */
class FakeScheduler : ProcessingScheduler {
    var resumed = 0
    override suspend fun request(id: String, job: ProcessingJob, requestModel: String?) = Unit
    override fun scheduleRetry(id: String, job: ProcessingJob, requestModel: String?, delay: Duration) = Unit
    override suspend fun resumeWaitingForKey() {
        resumed++
    }
    override suspend fun requestActionItems(id: String) = Unit
    override fun scheduleActionItemsRetry(id: String, delay: Duration) = Unit
    override fun cancel(id: String) = Unit
}

/** Settings held in memory; every write throws when [failWrites] is true. */
class FakeSettings : SettingsRepository {
    var failWrites = false
    override val settings = MutableStateFlow(AppSettings(DefaultModels.TRANSCRIPTION, DefaultModels.SUMMARY))
    override val onboardingCompleted = MutableStateFlow(true)
    private fun write(change: (AppSettings) -> AppSettings) {
        if (failWrites) throw IOException("disk full")
        settings.value = change(settings.value)
    }
    override suspend fun setTranscriptionModel(model: String) = write { it.copy(transcriptionModel = model) }
    override suspend fun setSummaryModel(model: String) = write { it.copy(summaryModel = model) }
    override suspend fun setRetryStrategy(strategy: RetryStrategy) = write { it.copy(retryStrategy = strategy) }
    override suspend fun setOnboardingCompleted() = Unit
    override suspend fun setTaskRemindersEnabled(enabled: Boolean) = write { it.copy(taskRemindersEnabled = enabled) }
    override suspend fun setThemeMode(mode: ThemeMode) = write { it.copy(themeMode = mode) }
}

/** Reminder scheduler that counts its calls. */
class FakeReminders : TaskReminderScheduler {
    var scheduled = 0
    var cancelled = 0
    override fun schedule() {
        scheduled++
    }
    override fun cancel() {
        cancelled++
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val keys = FakeKeys()
    private val checker = FakeChecker()
    private val scheduler = FakeScheduler()
    private val settings = FakeSettings()
    private val reminders = FakeReminders()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.newViewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(keys, ApiKeySaver(checker, keys, scheduler), settings, reminders)
        backgroundScope.launch { viewModel.state.collect {} }
        return viewModel
    }

    @Test
    fun `a working key is saved, the dialog closes and the card shows its last four`() = runTest(dispatcher) {
        val viewModel = newViewModel()
        assertEquals(ApiKeyState.Absent, viewModel.state.value.keyState)

        viewModel.onIntent(SettingsIntent.OpenKeyEntry)
        viewModel.onIntent(SettingsIntent.SaveKey("AIzaKey1234"))

        assertNull(viewModel.state.value.dialog)
        assertEquals(ApiKeyState.Present("1234"), viewModel.state.value.keyState)
        assertEquals(1, scheduler.resumed)
    }

    @Test
    fun `a rejected key keeps the dialog open with the rejection`() = runTest(dispatcher) {
        checker.answer = KeyCheck.REJECTED
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.OpenKeyEntry)
        viewModel.onIntent(SettingsIntent.SaveKey("AIzaWrong"))

        assertEquals(SettingsDialog.KeyEntry, viewModel.state.value.dialog)
        assertEquals(KeyFieldStatus.REJECTED, viewModel.state.value.entryStatus)
        assertNull(keys.saved)
    }

    @Test
    fun `offline the key is saved unchecked and the card says so until the dialog reopens`() = runTest(dispatcher) {
        checker.answer = KeyCheck.OFFLINE
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.OpenKeyEntry)
        viewModel.onIntent(SettingsIntent.SaveKey("AIzaKey1234"))
        assertTrue(viewModel.state.value.savedUnchecked)
        viewModel.onIntent(SettingsIntent.OpenKeyEntry)

        assertFalse(viewModel.state.value.savedUnchecked)
        assertEquals("AIzaKey1234", keys.saved)
    }

    @Test
    fun `a blank key is not checked`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.OpenKeyEntry)
        viewModel.onIntent(SettingsIntent.SaveKey("  "))

        assertEquals(KeyFieldStatus.NONE, viewModel.state.value.entryStatus)
        assertNull(keys.saved)
    }

    @Test
    fun `remove asks first, then deletes the key`() = runTest(dispatcher) {
        keys.saveKey("AIzaKey1234")
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.OpenRemove)
        assertEquals(SettingsDialog.ConfirmRemove, viewModel.state.value.dialog)
        assertEquals("AIzaKey1234", keys.saved)
        viewModel.onIntent(SettingsIntent.ConfirmRemove)

        assertNull(keys.saved)
        assertEquals(ApiKeyState.Absent, viewModel.state.value.keyState)
    }

    @Test
    fun `get a free key opens AI Studio`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.OpenAiStudio)

        assertEquals(SettingsEffect.OpenUrl(AI_STUDIO_KEY_URL), viewModel.effects.first())
    }

    @Test
    fun `the saved settings are shown`() = runTest(dispatcher) {
        settings.settings.value = settings.settings.value.copy(summaryModel = "gemini-3.5-flash", themeMode = ThemeMode.DARK)
        val viewModel = newViewModel()

        assertEquals("gemini-3.5-flash", viewModel.state.value.settings?.summaryModel)
        assertEquals(ThemeMode.DARK, viewModel.state.value.settings?.themeMode)
    }

    @Test
    fun `a model picked for summaries becomes the summary default only`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.OpenPicker(ModelPurpose.Summary))
        assertEquals(ModelPurpose.Summary, viewModel.state.value.picker)
        viewModel.onIntent(SettingsIntent.PickModel("gemini-3.5-flash-lite"))

        assertNull(viewModel.state.value.picker)
        assertEquals("gemini-3.5-flash-lite", settings.settings.value.summaryModel)
        assertEquals(DefaultModels.TRANSCRIPTION, settings.settings.value.transcriptionModel)
    }

    @Test
    fun `a custom transcription model is saved trimmed and a blank one is not saved`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.OpenPicker(ModelPurpose.Transcription))
        viewModel.onIntent(SettingsIntent.PickModel("  gemini-custom-1  "))
        assertEquals("gemini-custom-1", settings.settings.value.transcriptionModel)

        viewModel.onIntent(SettingsIntent.OpenPicker(ModelPurpose.Transcription))
        viewModel.onIntent(SettingsIntent.PickModel("   "))
        assertEquals("gemini-custom-1", settings.settings.value.transcriptionModel)
        assertNull(viewModel.state.value.picker)
    }

    @Test
    fun `switching reminders off cancels the reminder and switching on schedules it`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.SetTaskReminders(false))
        assertFalse(settings.settings.value.taskRemindersEnabled)
        assertEquals(1, reminders.cancelled)
        assertEquals(0, reminders.scheduled)

        viewModel.onIntent(SettingsIntent.SetTaskReminders(true))
        assertTrue(settings.settings.value.taskRemindersEnabled)
        assertEquals(1, reminders.scheduled)
    }

    @Test
    fun `a failed save reports it and keeps the reminder switch and schedule as they were`() = runTest(dispatcher) {
        settings.failWrites = true
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.SetTaskReminders(false))

        assertEquals(SettingsEffect.SaveFailed, viewModel.effects.first())
        assertEquals(true, viewModel.state.value.settings?.taskRemindersEnabled)
        assertEquals(0, reminders.cancelled)
    }

    @Test
    fun `the retries dialog saves the picked strategy and closes`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.OpenRetries)
        assertEquals(SettingsDialog.Retries, viewModel.state.value.dialog)
        viewModel.onIntent(SettingsIntent.PickRetryStrategy(RetryStrategy.LINEAR))

        assertNull(viewModel.state.value.dialog)
        assertEquals(RetryStrategy.LINEAR, viewModel.state.value.settings?.retryStrategy)
    }

    @Test
    fun `a picked theme is saved`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.PickTheme(ThemeMode.LIGHT))

        assertEquals(ThemeMode.LIGHT, settings.settings.value.themeMode)
    }

    @Test
    fun `blocked notifications are shown and Open settings opens the notification settings`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(SettingsIntent.NotificationsChecked(enabled = false))
        assertTrue(viewModel.state.value.notificationsBlocked)
        viewModel.onIntent(SettingsIntent.OpenNotificationSettings)
        assertEquals(SettingsEffect.OpenNotificationSettings, viewModel.effects.first())

        viewModel.onIntent(SettingsIntent.NotificationsChecked(enabled = true))
        assertFalse(viewModel.state.value.notificationsBlocked)
    }
}
