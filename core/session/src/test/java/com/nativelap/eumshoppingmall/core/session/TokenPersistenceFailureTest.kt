package com.nativelap.eumshoppingmall.core.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class TokenPersistenceFailureTest {
    @Test
    fun successfulTokenClearRemovesMemorySessionAndKeepsKey() {
        var keyAvailable = true
        var memoryToken: String? = "previous-token"

        commitOrRevokeTokens(
            commit = { true },
            invalidateKey = { keyAvailable = false },
            revokeInMemory = { memoryToken = null },
            onCommitted = { memoryToken = null },
        )

        assert(keyAvailable)
        assertNull(memoryToken)
    }

    @Test
    fun failedTokenDeletion_invalidatesKeyAndRevokesMemory() {
        var keyAvailable = true
        var memoryToken: String? = "previous-token"

        val failure = assertThrows(IllegalStateException::class.java) {
            commitOrRevokeTokens(
                commit = { false },
                invalidateKey = { keyAvailable = false },
                revokeInMemory = { memoryToken = null },
            )
        }

        assertFalse(keyAvailable)
        assertNull(memoryToken)
        assert(failure.message.orEmpty().contains("invalidated"))
    }

    @Test
    fun failedTokenDeletion_preservesMemorySessionWhenKeyInvalidationFails() {
        var memoryToken: String? = "previous-token"

        assertThrows(IllegalStateException::class.java) {
            commitOrRevokeTokens(
                commit = { false },
                invalidateKey = { error("keystore unavailable") },
                revokeInMemory = { memoryToken = null },
            )
        }

        org.junit.Assert.assertEquals("previous-token", memoryToken)
    }
}
