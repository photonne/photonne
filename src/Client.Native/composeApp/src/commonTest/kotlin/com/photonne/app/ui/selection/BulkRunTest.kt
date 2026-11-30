package com.photonne.app.ui.selection

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class BulkRunTest {

    @Test
    fun countsSuccessesAndFailuresWithoutStopping() = runTest {
        val seen = mutableListOf<String>()
        val outcome = runBulk(listOf("a", "b", "c"), concurrency = 1) { id ->
            seen += id
            if (id == "b") error("boom")
        }
        assertEquals(listOf("a", "b", "c"), seen)
        assertEquals(listOf("a", "c"), outcome.succeeded)
        assertEquals(listOf("b"), outcome.failed)
        assertEquals(3, outcome.total)
    }

    @Test
    fun emptyInputDoesNothing() = runTest {
        val outcome = runBulk(emptyList()) { error("never") }
        assertEquals(0, outcome.total)
    }

    @Test
    fun aBatchAnswerIsTheOutcome_withoutCallingEachOne() = runTest {
        val outcome = runBatchOrEach(
            listOf("a", "b", "c"),
            batch = { ids ->
                com.photonne.app.data.api.BatchResult(
                    succeeded = ids - "b",
                    failed = listOf(com.photonne.app.data.api.BatchFailure("b", "forbidden"))
                )
            }
        ) { error("one by one only without a batch") }

        assertEquals(listOf("a", "c"), outcome.succeeded)
        assertEquals(listOf("b"), outcome.failed)
    }

    @Test
    fun withoutABatch_onAnOlderServer_goesOneByOne() = runTest {
        val seen = mutableListOf<String>()
        val outcome = runBatchOrEach(listOf("a", "b"), batch = { null }) { id -> seen += id }

        assertEquals(listOf("a", "b"), seen.sorted())
        assertEquals(listOf("a", "b"), outcome.succeeded)
    }

    @Test
    fun aBatchRequestThatFails_failsEveryId() = runTest {
        val outcome = runBatchOrEach(listOf("a", "b"), batch = { error("offline") }) { error("never") }

        assertEquals(emptyList(), outcome.succeeded)
        assertEquals(listOf("a", "b"), outcome.failed)
    }
}
