package com.nativelap.eumshoppingmall.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.auth.AuthFailure
import com.nativelap.eumshoppingmall.core.domain.auth.AuthRepository
import com.nativelap.eumshoppingmall.core.domain.auth.ConfirmEmailVerificationUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.ConfirmPasswordResetUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.FindEmailUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.GetLegalDocumentUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.LegalDocument
import com.nativelap.eumshoppingmall.core.domain.auth.LegalDocumentType
import com.nativelap.eumshoppingmall.core.domain.auth.LoginUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.LogoutUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.RequestEmailVerificationUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.RequestPasswordResetUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.SignupUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.SocialLoginResult
import com.nativelap.eumshoppingmall.core.domain.auth.SocialProvider
import com.nativelap.eumshoppingmall.core.domain.auth.UpdateMarketingConsentUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Auth 화면 입력과 요청 진행 상태를 관리한다. */
data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val passwordConfirmation: String = "",
    val name: String = "",
    val phone: String = "",
    val code: String = "",
    val newPassword: String = "",
    val terms: Boolean = false,
    val privacy: Boolean = false,
    val marketing: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val isEmailVerified: Boolean = false,
    val isSocialSignupRequired: Boolean = false,
    val legalDocument: LegalDocumentUiState = LegalDocumentUiState.Idle,
)

sealed interface LegalDocumentUiState {
    data object Idle : LegalDocumentUiState
    data object Loading : LegalDocumentUiState
    data class Success(val document: LegalDocument) : LegalDocumentUiState
    data class Error(val message: String) : LegalDocumentUiState
}

/** Auth 화면에서 사용하는 사용자 동작을 domain use case에 연결한다. */
class AuthViewModel(
    private val repository: AuthRepository,
    private val loginUseCase: LoginUseCase,
    private val requestEmailVerification: RequestEmailVerificationUseCase,
    private val confirmEmailVerification: ConfirmEmailVerificationUseCase,
    private val signupUseCase: SignupUseCase,
    private val findEmailUseCase: FindEmailUseCase,
    private val requestPasswordReset: RequestPasswordResetUseCase,
    private val confirmPasswordReset: ConfirmPasswordResetUseCase,
    private val getLegalDocument: GetLegalDocumentUseCase,
    private val updateMarketingConsent: UpdateMarketingConsentUseCase,
    private val logoutUseCase: LogoutUseCase,
) : ViewModel() {
    private var emailVerificationToken: String? = null
    private var emailVerificationRequestFor: String? = null
    private var socialSignupToken: String? = null
    private var legalRequestActive = false
    private val mutableState = MutableStateFlow(AuthUiState())
    val state = mutableState.asStateFlow()

    override fun onCleared() {
        emailVerificationToken = null
        emailVerificationRequestFor = null
        socialSignupToken = null
        mutableState.value = AuthUiState()
        super.onCleared()
    }

    fun update(transform: AuthUiState.() -> AuthUiState) {
        val currentState = mutableState.value
        val updatedState = transform(currentState)
        if (currentState.email.trim() != updatedState.email.trim()) {
            val requestAddressChanged = emailVerificationRequestFor?.let { it != updatedState.email.trim() } == true
            val hadVerificationProgress = currentState.isEmailVerified || emailVerificationToken != null || currentState.code.isNotBlank() || requestAddressChanged
            emailVerificationToken = null
            if (requestAddressChanged) emailVerificationRequestFor = null
            mutableState.value = updatedState.copy(
                code = "",
                isEmailVerified = false,
                message = if (hadVerificationProgress) "이메일이 변경되었습니다. 다시 인증해 주세요." else updatedState.message,
                messageIsError = hadVerificationProgress || updatedState.messageIsError,
            )
        } else {
            mutableState.value = updatedState
        }
    }

    fun login(onSuccess: () -> Unit) = runRequest {
        loginUseCase(mutableState.value.email.trim(), mutableState.value.password)
        mutableState.update { it.copy(password = "", passwordConfirmation = "") }
        onSuccess()
    }

    fun socialLogin(provider: SocialProvider, token: String, onSignedIn: () -> Unit, onSignupRequired: () -> Unit) = runRequest {
        when (val result = repository.socialLogin(provider, token)) {
            is SocialLoginResult.SignedIn -> onSignedIn()

            is SocialLoginResult.SignupRequired -> {
                socialSignupToken = result.signupToken
                mutableState.update { it.copy(isSocialSignupRequired = true, email = result.email.orEmpty(), name = result.name.orEmpty()) }
                onSignupRequired()
            }
        }
    }

    fun reportSocialLoginFailure() {
        mutableState.update { it.copy(message = SOCIAL_LOGIN_FAILURE_MESSAGE, messageIsError = true) }
    }

    fun completeSocialSignup(onSuccess: () -> Unit) = runRequest {
        val value = mutableState.value
        val signupToken = socialSignupToken ?: return@runRequest
        repository.completeSocialSignup(
            signupToken,
            value.name.trim(),
            value.phone.trim().ifBlank { null },
            value.terms,
            value.privacy,
            value.marketing,
        )
        socialSignupToken = null
        onSuccess()
    }

    fun requestVerification() {
        if (mutableState.value.busy) return
        val requestedEmail = mutableState.value.email.trim()
        emailVerificationToken = null
        emailVerificationRequestFor = requestedEmail
        viewModelScope.launch {
            mutableState.update { it.copy(busy = true, message = null, messageIsError = false, code = "", isEmailVerified = false) }
            try {
                requestEmailVerification(requestedEmail)
                if (mutableState.value.email.trim() != requestedEmail) {
                    emailVerificationRequestFor = null
                    mutableState.update { it.copy(message = EMAIL_CHANGED_REVERIFY_MESSAGE, messageIsError = true, code = "", isEmailVerified = false) }
                } else {
                    mutableState.update { it.copy(message = EMAIL_VERIFICATION_SENT_MESSAGE, messageIsError = false) }
                }
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (_: AuthFailure) {
                emailVerificationRequestFor = null
                val message = if (mutableState.value.email.trim() != requestedEmail) {
                    EMAIL_CHANGED_REVERIFY_MESSAGE
                } else {
                    VERIFICATION_REQUEST_FAILURE_MESSAGE
                }
                mutableState.update { it.copy(message = message, messageIsError = true, isEmailVerified = false) }
            } catch (failure: Exception) {
                emailVerificationRequestFor = null
                val message = if (mutableState.value.email.trim() != requestedEmail) {
                    EMAIL_CHANGED_REVERIFY_MESSAGE
                } else {
                    NETWORK_RETRY_MESSAGE
                }
                mutableState.update { it.copy(message = message, messageIsError = true, isEmailVerified = false) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    fun confirmVerification() = runRequest {
        val email = mutableState.value.email.trim()
        val token = confirmEmailVerification(email, mutableState.value.code.trim())
        if (mutableState.value.email.trim() != email) {
            emailVerificationToken = null
            mutableState.update { it.copy(isEmailVerified = false, message = "이메일이 변경되었습니다. 다시 인증해 주세요.", messageIsError = true) }
            return@runRequest
        }
        emailVerificationToken = token
        mutableState.update { it.copy(isEmailVerified = true, message = "이메일 인증이 완료되었습니다.", messageIsError = false) }
    }

    fun signup(onComplete: () -> Unit) {
        val form = mutableState.value
        if (form.password != form.passwordConfirmation) {
            mutableState.update { it.copy(message = "비밀번호가 일치하지 않습니다.", messageIsError = true) }
            return
        }
        if (!form.isEmailVerified || emailVerificationToken == null) {
            mutableState.update { it.copy(message = "이메일 인증을 완료해 주세요.", messageIsError = true) }
            return
        }
        runRequest {
            val value = mutableState.value
            signupUseCase(value.email.trim(), value.name.trim(), value.password, value.phone.trim().ifBlank { null }, emailVerificationToken, value.terms, value.privacy, value.marketing)
            emailVerificationToken = null
            mutableState.update { it.copy(message = "가입이 완료되었습니다. 로그인해 주세요.", messageIsError = false) }
            onComplete()
        }
    }

    fun findEmail() {
        if (mutableState.value.busy) return
        viewModelScope.launch {
            mutableState.update { it.copy(busy = true, message = null, messageIsError = false) }
            try {
                findEmailUseCase(mutableState.value.name.trim(), mutableState.value.phone.trim())
                mutableState.update { it.copy(message = FIND_EMAIL_COMPLETION, messageIsError = false) }
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (failure: AuthFailure) {
                mutableState.update { it.copy(message = failure.error.userMessage, messageIsError = true) }
            } catch (failure: Exception) {
                mutableState.update { it.copy(message = NETWORK_RETRY_MESSAGE, messageIsError = true) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }

    fun sendResetCode() = runRequest {
        try {
            requestPasswordReset(mutableState.value.email.trim())
        } catch (cancellation: kotlinx.coroutines.CancellationException) {
            throw cancellation
        } catch (failure: AuthFailure) {
            mutableState.update { it.copy(message = failure.error.userMessage, messageIsError = true) }
            return@runRequest
        }
        mutableState.update { it.copy(message = PASSWORD_RESET_REQUEST_COMPLETION_MESSAGE, messageIsError = false) }
    }

    fun resetPassword() = runRequest {
        val value = mutableState.value
        confirmPasswordReset(value.email.trim(), value.code.trim(), value.newPassword)
        mutableState.update { it.copy(message = "비밀번호를 변경했습니다.", messageIsError = false) }
    }

    fun loadLegal(type: LegalDocumentType) {
        if (legalRequestActive) return
        legalRequestActive = true
        viewModelScope.launch {
            mutableState.update { it.copy(legalDocument = LegalDocumentUiState.Loading) }
            try {
                val document = getLegalDocument(type)
                mutableState.update { it.copy(legalDocument = LegalDocumentUiState.Success(document)) }
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (failure: AuthFailure) {
                mutableState.update { it.copy(legalDocument = LegalDocumentUiState.Error(failure.error.userMessage)) }
            } catch (failure: Exception) {
                mutableState.update { it.copy(legalDocument = LegalDocumentUiState.Error("약관을 불러오지 못했습니다. 다시 시도해 주세요.")) }
            } finally {
                legalRequestActive = false
            }
        }
    }

    fun saveMarketing(agreed: Boolean, onResult: (Boolean) -> Unit = {}) {
        if (mutableState.value.busy) return
        viewModelScope.launch {
            mutableState.update { it.copy(busy = true, message = null, messageIsError = false) }
            var succeeded = false
            try {
                updateMarketingConsent(agreed)
                mutableState.update { it.copy(marketing = agreed, message = "마케팅 수신 동의가 변경되었습니다.", messageIsError = false) }
                succeeded = true
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (failure: AuthFailure) {
                mutableState.update { it.copy(message = failure.error.userMessage, messageIsError = true) }
            } catch (failure: Exception) {
                mutableState.update { it.copy(message = NETWORK_RETRY_MESSAGE, messageIsError = true) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
            onResult(succeeded)
        }
    }

    fun logout(onComplete: () -> Unit) = runRequest {
        try {
            logoutUseCase()
        } finally {
            onComplete()
        }
    }

    private fun runRequest(block: suspend () -> Unit) {
        if (mutableState.value.busy) return
        viewModelScope.launch {
            mutableState.update { it.copy(busy = true, message = null, messageIsError = false) }
            try {
                block()
            } catch (cancellation: kotlinx.coroutines.CancellationException) {
                throw cancellation
            } catch (failure: AuthFailure) {
                mutableState.update { it.copy(message = failure.error.userMessage, messageIsError = true) }
            } catch (failure: Exception) {
                mutableState.update { it.copy(message = NETWORK_RETRY_MESSAGE, messageIsError = true) }
            } finally {
                mutableState.update { it.copy(busy = false) }
            }
        }
    }
}

private const val FIND_EMAIL_COMPLETION = "입력하신 정보가 확인되면 안내를 보내드립니다."
private const val SOCIAL_LOGIN_FAILURE_MESSAGE = "소셜 로그인을 완료하지 못했습니다. 다시 시도해 주세요."
private const val EMAIL_CHANGED_REVERIFY_MESSAGE = "이메일이 변경되었습니다. 다시 인증해 주세요."
private const val EMAIL_VERIFICATION_SENT_MESSAGE = "인증번호를 이메일로 보냈습니다."
private const val VERIFICATION_REQUEST_FAILURE_MESSAGE = "인증번호를 보낼 수 없습니다. 입력한 이메일을 확인한 뒤 다시 시도해 주세요."
private const val NETWORK_RETRY_MESSAGE = "네트워크 연결을 확인한 뒤 다시 시도해 주세요."
private const val PASSWORD_RESET_REQUEST_COMPLETION_MESSAGE = "입력하신 정보가 확인되면 안내를 보내드립니다."
