package com.nativelap.eumshoppingmall.feature.account.viewmodel

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WithdrawalCompletionTest {
    @Test
    fun successIsPublishedOnlyAfterSessionCleanup() = runTest {
        var sessionCleared = false
        var successPublished = false

        completeWithdrawal(
            onSessionCleanup = { sessionCleared = true },
            onSuccess = {
                assertTrue(sessionCleared)
                successPublished = true
            },
        )

        assertTrue(successPublished)
    }

    @Test
    fun cleanupFailureDoesNotPublishSuccessAndPropagates() = runTest {
        var successPublished = false
        var failurePropagated = false

        try {
            completeWithdrawal(
                onSessionCleanup = { error("local session clear failed") },
                onSuccess = { successPublished = true },
            )
        } catch (_: IllegalStateException) {
            // The route handles this as a generic failure and keeps the current login state.
            failurePropagated = true
        }

        assertTrue(failurePropagated)
        assertFalse(successPublished)
    }
}
