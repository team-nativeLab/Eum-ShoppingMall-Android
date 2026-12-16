package com.nativelap.eumshoppingmall.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/** 로그인 상태만 보관하며 토큰이나 계정 정보는 포함하지 않는다. */
@Stable
class EumLoginSession(private val isLoggedInState: MutableState<Boolean>) {
    private var authenticationChanged = false
    val isLoggedIn: Boolean get() = isLoggedInState.value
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
    fun updateSessionState(isLoggedIn: Boolean) {
        isLoggedInState.value = isLoggedIn
    }
}

@Composable
fun rememberEumLoginSession(initiallyLoggedIn: Boolean = false): EumLoginSession {
    val isLoggedInState = remember { mutableStateOf(initiallyLoggedIn) }
    return remember(isLoggedInState) { EumLoginSession(isLoggedInState) }
}

/** 늦게 도착한 종료 콜백이 새 세션을 지우지 않도록 현재 토큰을 확인한다. */
internal fun shouldResetAfterSessionEnd(snapshot: com.nativelap.eumshoppingmall.core.session.AccessTokenSnapshot?): Boolean = snapshot == null
