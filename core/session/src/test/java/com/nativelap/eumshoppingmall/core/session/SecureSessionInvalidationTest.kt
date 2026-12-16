package com.nativelap.eumshoppingmall.core.session

import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

class SecureSessionInvalidationTest {
    @Test
    fun clearFailureStillInvalidatesMemorySessionBeforeReportingFailure() {
        val currentTokens = AtomicReference(SessionTokens("access", 100L, "refresh", 200L))
        val sessionState = MutableStateFlow(true)
        var removeWasCalled = false

        var keyInvalidated = false
        assertThrows(IllegalStateException::class.java) {
            invalidateSessionBeforePersistedClear(currentTokens, sessionState, {
                removeWasCalled = true
                assertNull(currentTokens.get())
                assertFalse(sessionState.value)
                false
            }, { keyInvalidated = true })
        }

        assertTrue(removeWasCalled)
        assertNull(currentTokens.get())
        assertFalse(sessionState.value)
        assertTrue(keyInvalidated)
    }

    @Test
    fun clearFailureInvalidatesKeySoPersistedCiphertextCannotBeRecoveredAfterRestart() {
        val currentTokens = AtomicReference(SessionTokens("access", 100L, "refresh", 200L))
        val sessionState = MutableStateFlow(true)
        var encryptedTokensRemain = true
        var keyAvailable = true

        assertThrows(IllegalStateException::class.java) {
            invalidateSessionBeforePersistedClear(currentTokens, sessionState, {
                false
            }, { keyAvailable = false })
        }

        val restartedStoreCanDecrypt = encryptedTokensRemain && keyAvailable
        assertFalse(restartedStoreCanDecrypt)
    }

    @Test
    fun refreshStartedBeforeClearCannotRestoreSessionAfterClearCompletes() {
        val currentTokens = AtomicReference(SessionTokens("old-access", 100L, "old-refresh", 200L))
        val sessionState = MutableStateFlow(true)
        val refreshEnteredPersist = CountDownLatch(1)
        val allowRefreshPersist = CountDownLatch(1)
        val clearFinished = CountDownLatch(1)
        var refreshSaved = true

        val refreshThread = Thread {
            refreshSaved = persistRefreshedSessionIfCurrent(
                currentTokens,
                "old-refresh",
                SessionTokens("new-access", 300L, "new-refresh", 400L),
            ) {
                refreshEnteredPersist.countDown()
                check(allowRefreshPersist.await(2, TimeUnit.SECONDS))
                currentTokens.set(it)
                sessionState.value = true
            }
        }
        refreshThread.start()
        assertTrue(refreshEnteredPersist.await(2, TimeUnit.SECONDS))

        val clearThread = Thread {
            invalidateSessionBeforePersistedClear(currentTokens, sessionState, { true }, {})
            clearFinished.countDown()
        }
        clearThread.start()
        allowRefreshPersist.countDown()
        refreshThread.join(2_000)
        clearThread.join(2_000)

        assertTrue(clearFinished.await(2, TimeUnit.SECONDS))
        assertTrue(refreshSaved)
        assertNull(currentTokens.get())
        assertFalse(sessionState.value)
    }

    @Test
    fun staleRefreshResponseAfterClearIsRejected() {
        val currentTokens = AtomicReference<SessionTokens?>(null)
        var persistCalled = false
        val saved = persistRefreshedSessionIfCurrent(
            currentTokens,
            "old-refresh",
            SessionTokens("new-access", 300L, "new-refresh", 400L),
        ) { persistCalled = true }

        assertFalse(saved)
        assertFalse(persistCalled)
        assertNull(currentTokens.get())
    }
}
