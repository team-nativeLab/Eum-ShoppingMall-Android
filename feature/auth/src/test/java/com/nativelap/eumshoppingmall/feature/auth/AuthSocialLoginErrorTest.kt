package com.nativelap.eumshoppingmall.feature.auth

import com.kakao.sdk.common.model.ClientError
import com.kakao.sdk.common.model.ClientErrorCause
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthSocialLoginErrorTest {
    @Test
    fun kakaoUserCancellationIsQuiet() {
        val error = ClientError(ClientErrorCause.Cancelled, "cancelled")

        assertTrue(error.isKakaoUserCancellation())
    }

    @Test
    fun otherKakaoErrorsAreReported() {
        val error = IllegalStateException("provider details")

        assertFalse(error.isKakaoUserCancellation())
    }

    @Test
    fun missingKakaoErrorIsReportedWhenNoTokenWasReturned() {
        assertFalse(null.isKakaoUserCancellation())
    }
}
