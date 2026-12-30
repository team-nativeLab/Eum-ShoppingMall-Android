package com.nativelap.eumshoppingmall.feature.auth

import com.nativelap.eumshoppingmall.core.domain.auth.AuthError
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
import com.nativelap.eumshoppingmall.core.domain.auth.MarketingConsent
import com.nativelap.eumshoppingmall.core.domain.auth.RequestEmailVerificationUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.RequestPasswordResetUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.SignupResult
import com.nativelap.eumshoppingmall.core.domain.auth.SignupUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.SocialLoginResult
import com.nativelap.eumshoppingmall.core.domain.auth.SocialProvider
import com.nativelap.eumshoppingmall.core.domain.auth.UpdateMarketingConsentUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeAuthRepository()
    private val viewModel = createViewModel(repository)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun signupAfterEmailChangeDoesNotReusePreviousVerificationToken() = runTest(dispatcher) {
        viewModel.update { copy(email = "first@example.com", code = "code") }
        viewModel.requestVerification()
        advanceUntilIdle()
        viewModel.confirmVerification()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.isEmailVerified)

        viewModel.update { copy(email = "second@example.com", terms = true, privacy = true) }
        assertFalse(viewModel.state.value.isEmailVerified)
        assertEquals("이메일이 변경되었습니다. 다시 인증해 주세요.", viewModel.state.value.message)
        viewModel.signup {}
        advanceUntilIdle()

        assertTrue(repository.signupVerificationTokens.isEmpty())
        assertEquals("이메일 인증을 완료해 주세요.", viewModel.state.value.message)
    }

    @Test
    fun legalDocumentFailureCanBeRetriedToSuccess() = runTest(dispatcher) {
        repository.failLegalDocument = true
        viewModel.loadLegal(LegalDocumentType.Terms)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.legalDocument is LegalDocumentUiState.Error)

        repository.failLegalDocument = false
        viewModel.loadLegal(LegalDocumentType.Terms)
        advanceUntilIdle()

        val legalState = viewModel.state.value.legalDocument
        assertTrue(legalState is LegalDocumentUiState.Success)
        assertEquals("Terms body", (legalState as LegalDocumentUiState.Success).document.body)
    }

    @Test
    fun legalDocumentLoadsWhileAnotherAuthRequestIsBusy() = runTest(dispatcher) {
        repository.emailVerificationGate = CompletableDeferred()
        repository.legalDocumentGate = CompletableDeferred()
        viewModel.update { copy(email = "member@example.com") }

        viewModel.requestVerification()
        runCurrent()
        assertTrue(viewModel.state.value.busy)

        viewModel.loadLegal(LegalDocumentType.Terms)
        runCurrent()
        assertTrue(viewModel.state.value.legalDocument is LegalDocumentUiState.Loading)

        repository.legalDocumentGate?.complete(LegalDocument("terms", "v1", "Terms", "today", "Terms body"))
        runCurrent()

        assertEquals("Terms body", (viewModel.state.value.legalDocument as LegalDocumentUiState.Success).document.body)
        assertTrue(viewModel.state.value.busy)
        repository.emailVerificationGate?.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.busy)
    }

    @Test
    fun passwordResetRequestSeparatesSuccessfulResponseFromRateLimitFailure() = runTest(dispatcher) {
        viewModel.update { copy(email = "member@example.com") }
        viewModel.sendResetCode()
        advanceUntilIdle()
        val successMessage = viewModel.state.value.message
        assertEquals(false, viewModel.state.value.messageIsError)

        repository.resetRequestFailure = AuthFailure(429, AuthError.TooManyRequests, retryAfter = "60")
        viewModel.sendResetCode()
        advanceUntilIdle()

        assertEquals(AuthError.TooManyRequests.userMessage, viewModel.state.value.message)
        assertFalse(successMessage == viewModel.state.value.message)
        assertEquals(true, viewModel.state.value.messageIsError)

        repository.resetRequestFailure = IllegalStateException()
        viewModel.sendResetCode()
        advanceUntilIdle()
        assertEquals("네트워크 연결을 확인한 뒤 다시 시도해 주세요.", viewModel.state.value.message)
        assertFalse(successMessage == viewModel.state.value.message)
        assertEquals(true, viewModel.state.value.messageIsError)
    }

    @Test
    fun findEmailOnlyShowsCompletionForSuccessfulResponse() = runTest(dispatcher) {
        viewModel.update { copy(name = "User", phone = "01012345678") }
        viewModel.findEmail()
        advanceUntilIdle()

        assertEquals("입력하신 정보가 확인되면 안내를 보내드립니다.", viewModel.state.value.message)
        assertEquals(false, viewModel.state.value.messageIsError)

        repository.findEmailFailure = AuthFailure(400, AuthError.InvalidInput)
        viewModel.findEmail()
        advanceUntilIdle()

        assertEquals(AuthError.InvalidInput.userMessage, viewModel.state.value.message)
        assertEquals(true, viewModel.state.value.messageIsError)

        repository.findEmailFailure = AuthFailure(null, AuthError.Network)
        viewModel.findEmail()
        advanceUntilIdle()

        assertEquals(AuthError.Network.userMessage, viewModel.state.value.message)
        assertEquals(true, viewModel.state.value.messageIsError)
    }

    @Test
    fun emailVerificationSuccessForOldAddressIsDiscarded() = runTest(dispatcher) {
        repository.emailVerificationGate = CompletableDeferred()
        viewModel.update { copy(email = "first@example.com") }
        viewModel.requestVerification()
        runCurrent()
        viewModel.update { copy(email = "second@example.com") }
        repository.emailVerificationGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals("이메일이 변경되었습니다. 다시 인증해 주세요.", viewModel.state.value.message)
        assertEquals(listOf("first@example.com"), repository.requestedVerificationEmails)
    }

    @Test
    fun duplicateEmailIsHiddenDuringVerificationAndShownForSignupResponse() = runTest(dispatcher) {
        val duplicateEmailFailure = AuthFailure(null, AuthError.EmailAlreadyExists)
        viewModel.update { copy(email = "member@example.com") }
        repository.verificationFailure = duplicateEmailFailure

        viewModel.requestVerification()
        advanceUntilIdle()

        assertEquals("인증번호를 보낼 수 없습니다. 입력한 이메일을 확인한 뒤 다시 시도해 주세요.", viewModel.state.value.message)
        assertFalse(viewModel.state.value.message == AuthError.EmailAlreadyExists.userMessage)

        repository.verificationFailure = null
        repository.signupFailure = duplicateEmailFailure
        viewModel.requestVerification()
        advanceUntilIdle()
        viewModel.update { copy(code = "123456", terms = true, privacy = true) }
        viewModel.confirmVerification()
        advanceUntilIdle()
        viewModel.signup {}
        advanceUntilIdle()

        assertEquals(AuthError.EmailAlreadyExists.userMessage, viewModel.state.value.message)
    }

    @Test
    fun marketingConsentFailureReportsUnsuccessfulResult() = runTest(dispatcher) {
        repository.marketingConsentFailure = AuthFailure(null, AuthError.ServiceUnavailable)
        var result: Boolean? = null

        viewModel.saveMarketing(false) { succeeded -> result = succeeded }
        advanceUntilIdle()

        assertEquals(false, result)
        assertEquals(AuthError.ServiceUnavailable.userMessage, viewModel.state.value.message)
    }

    @Test
    fun marketingConsentSuccessReportsSuccessfulResult() = runTest(dispatcher) {
        var result: Boolean? = null

        viewModel.saveMarketing(false) { succeeded -> result = succeeded }
        advanceUntilIdle()

        assertEquals(true, result)
        assertEquals("마케팅 수신 동의가 변경되었습니다.", viewModel.state.value.message)
    }

    @Test
    fun socialLoginFailureShowsGenericMessageWithoutProviderErrorDetails() = runTest(dispatcher) {
        viewModel.reportSocialLoginFailure()

        assertEquals("소셜 로그인을 완료하지 못했습니다. 다시 시도해 주세요.", viewModel.state.value.message)
    }
}

private class FakeAuthRepository : AuthRepository {
    val signupVerificationTokens = mutableListOf<String?>()
    val requestedVerificationEmails = mutableListOf<String>()
    var failLegalDocument = false
    var emailVerificationGate: CompletableDeferred<Unit>? = null
    var legalDocumentGate: CompletableDeferred<LegalDocument>? = null
    var resetRequestFailure: Exception? = null
    var findEmailFailure: Exception? = null
    var marketingConsentFailure: Exception? = null
    var verificationFailure: Exception? = null
    var signupFailure: Exception? = null

    override suspend fun login(email: String, password: String) = Unit
    override suspend fun socialLogin(provider: SocialProvider, token: String) = SocialLoginResult.SignedIn
    override suspend fun completeSocialSignup(signupToken: String, name: String, phone: String?, termsAgreed: Boolean, privacyAgreed: Boolean, marketingAgreed: Boolean?) = Unit
    override suspend fun requestEmailVerification(email: String): String {
        verificationFailure?.let { throw it }
        requestedVerificationEmails += email
        emailVerificationGate?.await()
        return "expires"
    }
    override suspend fun confirmEmailVerification(email: String, code: String) = String(CharArray(3) { 'x' })
    override suspend fun signup(email: String, name: String, password: String, phone: String?, verificationToken: String?, termsAgreed: Boolean, privacyAgreed: Boolean, marketingAgreed: Boolean?): SignupResult {
        signupFailure?.let { throw it }
        signupVerificationTokens += verificationToken
        return SignupResult(email, name)
    }
    override suspend fun findEmail(name: String, phone: String) {
        findEmailFailure?.let { throw it }
    }
    override suspend fun requestPasswordReset(email: String) {
        resetRequestFailure?.let { throw it }
    }
    override suspend fun confirmPasswordReset(email: String, code: String, newPassword: String) = Unit
    override suspend fun getLegalDocument(type: LegalDocumentType): LegalDocument {
        if (failLegalDocument) throw AuthFailure(null, AuthError.ServiceUnavailable)
        legalDocumentGate?.let { return it.await() }
        return LegalDocument(type.wireValue, "v1", type.name, "today", "Terms body")
    }
    override suspend fun updateMarketingConsent(agreed: Boolean): MarketingConsent {
        marketingConsentFailure?.let { throw it }
        return MarketingConsent(agreed, "today")
    }
    override suspend fun logout() = Unit
    override suspend fun restoreSession() = false
}

private fun createViewModel(repository: AuthRepository) = AuthViewModel(
    repository,
    LoginUseCase(repository),
    RequestEmailVerificationUseCase(repository),
    ConfirmEmailVerificationUseCase(repository),
    SignupUseCase(repository),
    FindEmailUseCase(repository),
    RequestPasswordResetUseCase(repository),
    ConfirmPasswordResetUseCase(repository),
    GetLegalDocumentUseCase(repository),
    UpdateMarketingConsentUseCase(repository),
    LogoutUseCase(repository),
)
