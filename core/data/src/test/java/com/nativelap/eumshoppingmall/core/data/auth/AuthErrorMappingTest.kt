package com.nativelap.eumshoppingmall.core.data.auth

import com.nativelap.eumshoppingmall.core.domain.auth.AuthError
import com.nativelap.eumshoppingmall.core.network.ApiError
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthErrorMappingTest {
    @Test
    fun networkApiErrorMapsToRetryableDomainError() {
        assertEquals(AuthError.Network, ApiError.Network("offline").toAuthError())
    }

    @Test
    fun knownServerCodesMapToTypedDomainErrors() {
        assertEquals(AuthError.EmailAlreadyExists, "EMAIL_ALREADY_EXISTS".toAuthError())
        assertEquals(AuthError.LoginLocked, "LOGIN_LOCKED".toAuthError())
        assertEquals(AuthError.ServiceUnavailable, "SERVICE_UNAVAILABLE".toAuthError())
        assertEquals(AuthError.TooManyRequests, "TOO_MANY_REQUESTS".toAuthError())
    }

    @Test
    fun unknownOrMissingServerCodesMapToGenericDomainError() {
        assertEquals(AuthError.Unknown, "FUTURE_CODE".toAuthError())
        assertEquals(AuthError.Unknown, null.toAuthError())
    }
}
