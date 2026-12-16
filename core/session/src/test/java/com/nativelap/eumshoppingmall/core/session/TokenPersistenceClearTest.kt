package com.nativelap.eumshoppingmall.core.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class TokenPersistenceClearTest {
    @Test
    fun sessionRefreshExpiryIsValidOnlyBeforeItsAbsoluteEpochMillis() {
        val tokens = SessionTokens("access", 2_000, "refresh", 3_000)

        assertTrue(tokens.hasValidRefreshToken(2_999))
        assertFalse(tokens.hasValidRefreshToken(3_000))
    }

    @Test
    fun failedPreferenceClearInvalidatesKeyAndPublishesClearedState() {
        var keyInvalidated = false
        var sessionCleared = false

        clearTokenPersistence(
            clearPreferences = { false },
            invalidateKey = { keyInvalidated = true },
            onCleared = { sessionCleared = true },
        )

        assertTrue(keyInvalidated)
        assertTrue(sessionCleared)
    }

    @Test
    fun failedPreferenceClearAndKeyInvalidationPropagatesBothFailures() {
        val invalidationFailure = IllegalStateException("keystore unavailable")
        var sessionCleared = false

        val clearFailure = runCatching {
            clearTokenPersistence(
                clearPreferences = { false },
                invalidateKey = { throw invalidationFailure },
                onCleared = { sessionCleared = true },
            )
        }.exceptionOrNull()

        assertTrue(clearFailure is IllegalStateException)
        assertEquals("Unable to clear secure token preferences", clearFailure?.message)
        assertSame(invalidationFailure, clearFailure?.suppressed?.single())
        assertFalse(sessionCleared)
    }

    @Test
    fun successfulPreferenceClearSkipsKeyInvalidation() {
        var keyInvalidated = false
        var sessionCleared = false

        clearTokenPersistence(
            clearPreferences = { true },
            invalidateKey = { keyInvalidated = true },
            onCleared = { sessionCleared = true },
        )

        assertFalse(keyInvalidated)
        assertTrue(sessionCleared)
    }
}
