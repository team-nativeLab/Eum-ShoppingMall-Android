package com.nativelap.eumshoppingmall.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/**
 * 로그인 여부만 보관하는 세션 홀더.
 *
 * 이메일·비밀번호·토큰은 담지 않는다. 초기 상태는 세션 저장소를 기준으로 만든다.
 */
@Stable
class EumLoginSession(
    private val isLoggedInState: MutableState<Boolean>,
) {
    private var authenticationChanged = false
    val isLoggedIn: Boolean
        get() = isLoggedInState.value

    // 인증이 성공한 직후에만 호출한다.
    fun markLoggedIn() {
        authenticationChanged = true
        isLoggedInState.value = true
    }

    fun markLoggedOut() {
        authenticationChanged = true
        isLoggedInState.value = false
    }

    fun restoreSession(restored: Boolean) {
        if (!authenticationChanged) isLoggedInState.value = restored
    }
}

@Composable
fun rememberEumLoginSession(initiallyLoggedIn: Boolean = false): EumLoginSession {
    val isLoggedInState = remember(initiallyLoggedIn) { mutableStateOf(initiallyLoggedIn) }
    return remember(isLoggedInState) { EumLoginSession(isLoggedInState) }
}
