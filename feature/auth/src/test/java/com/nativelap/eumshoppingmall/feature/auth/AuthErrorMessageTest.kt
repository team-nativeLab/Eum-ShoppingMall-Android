package com.nativelap.eumshoppingmall.feature.auth

import com.nativelap.eumshoppingmall.core.domain.auth.AuthError
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthErrorMessageTest {
    @Test
    fun typedAuthenticationErrorsProvideActionableMessages() {
        assertEquals("이미 가입된 이메일입니다. 로그인해 주세요.", AuthError.EmailAlreadyExists.userMessage)
        assertEquals("추가 인증 설정이 필요합니다. 고객센터에 문의해 주세요.", AuthError.CaptchaRequired.userMessage)
        assertEquals("로그인 시도가 제한되었습니다. 잠시 후 다시 시도해 주세요.", AuthError.LoginLocked.userMessage)
    }

    @Test
    fun unknownAuthenticationErrorUsesGenericMessage() {
        assertEquals("요청을 처리하지 못했습니다. 입력 내용을 확인해 주세요.", AuthError.Unknown.userMessage)
    }
}
