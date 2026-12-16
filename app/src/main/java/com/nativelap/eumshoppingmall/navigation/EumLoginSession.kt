package com.nativelap.eumshoppingmall.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/** 로그인 상태만 보관하며 토큰이나 계정 정보는 포함하지 않는다. */
@Stable
class EumLoginSession(private val isLoggedInState: MutableState<Boolean>) {
    val isLoggedIn: Boolean get() = isLoggedInState.value
    fun markLoggedIn() {
        isLoggedInState.value = true
    }
    fun markLoggedOut() {
        isLoggedInState.value = false
    }
    fun updateSessionState(isLoggedIn: Boolean) {
        isLoggedInState.value = isLoggedIn
    }
}

@Composable
fun rememberEumLoginSession(initiallyLoggedIn: Boolean = false): EumLoginSession {
    val isLoggedInState = remember(initiallyLoggedIn) { mutableStateOf(initiallyLoggedIn) }
    return remember(isLoggedInState) { EumLoginSession(isLoggedInState) }
}
