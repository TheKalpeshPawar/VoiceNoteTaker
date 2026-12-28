package com.thekalpeshpawar.recap.feature.settings.impl

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.data.utils.ApiKeyChecker
import com.thekalpeshpawar.recap.core.data.utils.ApiKeySaver
import com.thekalpeshpawar.recap.core.data.utils.ProcessingScheduler
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.KeyCheck
import com.thekalpeshpawar.recap.core.model.ProcessingJob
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

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val keys = FakeKeys()
    private val checker = FakeChecker()
    private val scheduler = FakeScheduler()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.newViewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(keys, ApiKeySaver(checker, keys, scheduler))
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
}
