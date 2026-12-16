package com.nativelap.eumshoppingmall.ui.auth

internal object UnavailableLoginAuthenticator : LoginAuthenticator {
    override suspend fun authenticate(email: String, password: CharArray): LoginAuthResult = LoginAuthResult.ServiceUnavailable
}
