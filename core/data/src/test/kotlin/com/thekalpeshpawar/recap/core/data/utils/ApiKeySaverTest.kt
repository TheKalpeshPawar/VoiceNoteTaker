package com.thekalpeshpawar.recap.core.data.utils

import com.thekalpeshpawar.recap.core.data.repository.ApiKeyRepository
import com.thekalpeshpawar.recap.core.model.ApiKeyState
import com.thekalpeshpawar.recap.core.model.KeyCheck
import com.thekalpeshpawar.recap.core.model.ProcessingJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.io.IOException
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration

class ApiKeySaverTest {

    private class Checker(var answer: KeyCheck = KeyCheck.VALID, var error: Exception? = null) : ApiKeyChecker {
        var checked: String? = null
        override suspend fun check(key: String): KeyCheck {
            checked = key
            error?.let { throw it }
            return answer
        }
    }

    private class Keys : ApiKeyRepository {
        var saved: String? = null
        override val keyState: Flow<ApiKeyState> = flowOf(ApiKeyState.Absent)
        override suspend fun currentKey() = saved
        override suspend fun saveKey(key: String) {
            saved = key
        }
        override suspend fun removeKey() {
            saved = null
        }
    }

    private class Scheduler : ProcessingScheduler {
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

    private val checker = Checker()
    private val keys = Keys()
    private val scheduler = Scheduler()
    private val saver = ApiKeySaver(checker, keys, scheduler)

    @Test
    fun `a working key is saved trimmed and waiting notes restart`() = runTest {
        assertEquals(KeySaveResult.SAVED, saver.save("  AIzaKey123  "))

        assertEquals("AIzaKey123", checker.checked)
        assertEquals("AIzaKey123", keys.saved)
        assertEquals(1, scheduler.resumed)
    }

    @Test
    fun `a rejected key is not saved and nothing restarts`() = runTest {
        checker.answer = KeyCheck.REJECTED

        assertEquals(KeySaveResult.REJECTED, saver.save("AIzaWrong"))

        assertNull(keys.saved)
        assertEquals(0, scheduler.resumed)
    }

    @Test
    fun `offline the key is saved unchecked`() = runTest {
        checker.answer = KeyCheck.OFFLINE

        assertEquals(KeySaveResult.SAVED_UNCHECKED, saver.save("AIzaKey123"))

        assertEquals("AIzaKey123", keys.saved)
        assertEquals(1, scheduler.resumed)
    }

    @Test
    fun `an unexpected check error saves the key unchecked`() = runTest {
        checker.error = IOException("server error")

        assertEquals(KeySaveResult.SAVED_UNCHECKED, saver.save("AIzaKey123"))

        assertEquals("AIzaKey123", keys.saved)
    }
}
