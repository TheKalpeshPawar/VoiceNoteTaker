package com.thekalpeshpawar.recap.feature.onboarding.impl

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.repository.SettingsRepository
import com.thekalpeshpawar.recap.core.data.utils.ApiKeyChecker
import com.thekalpeshpawar.recap.core.data.utils.ApiKeySaver
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.AppSettings
import com.thekalpeshpawar.recap.core.model.KeyCheck
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import com.thekalpeshpawar.recap.core.model.RetryStrategy
import com.thekalpeshpawar.recap.core.model.ThemeMode
import com.thekalpeshpawar.recap.core.ui.KeyFieldStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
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
import kotlin.test.assertNull
import kotlin.test.assertTrue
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


/** Settings in memory, with the onboarding flag. */
class FakeOnboardingSettings : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings("gemini-3.5-flash-lite", "gemini-3.8-flash"))
    override val onboardingCompleted = MutableStateFlow(false)
    override suspend fun setTranscriptionModel(model: String) = settings.update { it.copy(transcriptionModel = model) }
    override suspend fun setSummaryModel(model: String) = settings.update { it.copy(summaryModel = model) }
    override suspend fun setRetryStrategy(strategy: RetryStrategy) = Unit
    override suspend fun setOnboardingCompleted() {
        onboardingCompleted.value = true
    }
    override suspend fun setTaskRemindersEnabled(enabled: Boolean) = Unit
    override suspend fun setThemeMode(mode: ThemeMode) = Unit
}

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val keys = FakeKeys()
    private val checker = FakeChecker()
    private val scheduler = FakeScheduler()
    private val settings = FakeOnboardingSettings()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.newViewModel(): OnboardingViewModel {
        val viewModel = OnboardingViewModel(settings, ApiKeySaver(checker, keys, scheduler))
        backgroundScope.launch { viewModel.state.collect {} }
        return viewModel
    }

    @Test
    fun `check saves a working key and says it works`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(OnboardingIntent.KeyChanged("AIzaKey1234"))
        viewModel.onIntent(OnboardingIntent.CheckKey)

        assertEquals(KeyFieldStatus.VALID, viewModel.state.value.keyStatus)
        assertEquals("AIzaKey1234", keys.saved)
    }

    @Test
    fun `a rejected key is not saved and editing clears the message`() = runTest(dispatcher) {
        checker.answer = KeyCheck.REJECTED
        val viewModel = newViewModel()

        viewModel.onIntent(OnboardingIntent.KeyChanged("AIzaWrong"))
        viewModel.onIntent(OnboardingIntent.CheckKey)
        assertEquals(KeyFieldStatus.REJECTED, viewModel.state.value.keyStatus)
        viewModel.onIntent(OnboardingIntent.KeyChanged("AIzaWrong2"))

        assertEquals(KeyFieldStatus.NONE, viewModel.state.value.keyStatus)
        assertNull(keys.saved)
    }

    @Test
    fun `picked models are saved to settings`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(OnboardingIntent.OpenPicker(ModelPurpose.Summary))
        viewModel.onIntent(OnboardingIntent.PickModel("gemini-3.5-flash"))

        assertEquals("gemini-3.5-flash", settings.settings.value.summaryModel)
        assertEquals("gemini-3.5-flash", viewModel.state.value.summaryModel)
        assertNull(viewModel.state.value.picker)
    }

    @Test
    fun `skip finishes without a key and marks onboarding done`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(OnboardingIntent.Skip)

        assertEquals(OnboardingEffect.Finished, viewModel.effects.first())
        assertTrue(settings.onboardingCompleted.value)
        assertNull(keys.saved)
    }

    @Test
    fun `done saves a key that was typed but not checked`() = runTest(dispatcher) {
        val viewModel = newViewModel()

        viewModel.onIntent(OnboardingIntent.KeyChanged("AIzaKey1234"))
        viewModel.onIntent(OnboardingIntent.Done)

        assertEquals(OnboardingEffect.Finished, viewModel.effects.first())
        assertEquals("AIzaKey1234", keys.saved)
        assertEquals(1, scheduler.resumed)
    }

    @Test
    fun `done stays on the screen when the typed key is rejected`() = runTest(dispatcher) {
        checker.answer = KeyCheck.REJECTED
        val viewModel = newViewModel()

        viewModel.onIntent(OnboardingIntent.KeyChanged("AIzaWrong"))
        viewModel.onIntent(OnboardingIntent.Done)

        assertEquals(KeyFieldStatus.REJECTED, viewModel.state.value.keyStatus)
        assertEquals(false, settings.onboardingCompleted.value)
    }
}
