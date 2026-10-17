package com.thekalpeshpawar.recap.core.common.result

import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs


class ResultTest {

    @Test
    fun `asResult emits loading then each value as success`() = runTest {

        val results = flowOf(1,2).asResult().toList()

        assertEquals(expected = 3, results.size)
        assertEquals(expected = Result.Loading, results[0])
        assertEquals(
            expected = listOf(Result.Loading, Result.Success(1), Result.Success(2)),
            actual = results
        )
    }

    @Test
    fun `asResult ends with error when the flow throws`() = runTest {

        val failure = IllegalStateException("failure")
        val results = flow {
            emit(1)
            throw failure
        }.asResult().toList()


        assertEquals(expected = 3, results.size)
        assertEquals(expected = Result.Loading, results[0])
        assertEquals(Result.Success(1), results[1])
        val error = assertIs<Result.Error>(results[2])
        assertEquals(expected = failure, error.exception)
    }

}