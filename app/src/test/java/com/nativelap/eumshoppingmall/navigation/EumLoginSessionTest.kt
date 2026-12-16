package com.nativelap.eumshoppingmall.navigation

import com.nativelap.eumshoppingmall.core.session.AccessTokenSnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EumLoginSessionTest {
    @Test
    fun delayedLogoutOrExpiryDoesNotResetNewSession() {
        assertTrue(shouldResetAfterSessionEnd(null))
        assertFalse(shouldResetAfterSessionEnd(AccessTokenSnapshot("new", 2L)))
    }

    @Test
    fun sessionStateUpdatesUseSameHolder() {
        val session = EumLoginSession(androidx.compose.runtime.mutableStateOf(true))
        session.updateSessionState(false)
        assertFalse(session.isLoggedIn)
        session.updateSessionState(true)
        assertTrue(session.isLoggedIn)
    }
}
