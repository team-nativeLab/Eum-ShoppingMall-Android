package com.nativelap.eumshoppingmall.core.domain.auth

interface AuthRepository {
    suspend fun login(email: String, password: String)
    suspend fun socialLogin(provider: SocialProvider, token: String): SocialLoginResult
    suspend fun completeSocialSignup(signupToken: String, name: String, phone: String?, termsAgreed: Boolean, privacyAgreed: Boolean, marketingAgreed: Boolean?)
    suspend fun requestEmailVerification(email: String): String
    suspend fun confirmEmailVerification(email: String, code: String): String
    suspend fun signup(email: String, name: String, password: String, phone: String?, verificationToken: String?, termsAgreed: Boolean, privacyAgreed: Boolean, marketingAgreed: Boolean?): SignupResult
    suspend fun findEmail(name: String, phone: String)
    suspend fun requestPasswordReset(email: String)
    suspend fun confirmPasswordReset(email: String, code: String, newPassword: String)
    suspend fun getLegalDocument(type: LegalDocumentType): LegalDocument
    suspend fun updateMarketingConsent(agreed: Boolean): MarketingConsent
    suspend fun logout()
    suspend fun restoreSession(): Boolean
}

enum class SocialProvider(val wireValue: String) { Kakao("kakao"), Google("google") }
enum class LegalDocumentType(val wireValue: String) { Terms("terms"), Privacy("privacy") }
sealed interface SocialLoginResult {
    data object SignedIn : SocialLoginResult
    data class SignupRequired(val signupToken: String, val provider: SocialProvider, val email: String?, val name: String?) : SocialLoginResult
}
data class SignupResult(val email: String, val name: String)
data class LegalDocument(val type: String, val version: String, val title: String, val effectiveAt: String, val body: String)
data class MarketingConsent(val agreed: Boolean, val changedAt: String)
class AuthFailure(
    val httpStatus: Int?,
    val error: AuthError,
    val fieldErrors: List<Pair<String?, String?>> = emptyList(),
    val retryAfter: String? = null,
) : Exception()

enum class AuthError(val userMessage: String) {
    Network("네트워크 연결을 확인한 뒤 다시 시도해 주세요."),
    TooManyRequests("요청이 많습니다. 잠시 후 다시 시도해 주세요."),
    LoginFailed("이메일 또는 비밀번호를 확인해 주세요."),
    LoginLocked("로그인 시도가 제한되었습니다. 잠시 후 다시 시도해 주세요."),
    AccountSuspended("이용이 제한된 계정입니다. 고객센터에 문의해 주세요."),
    EmailAlreadyExists("이미 가입된 이메일입니다. 로그인해 주세요."),
    CaptchaRequired("추가 인증 설정이 필요합니다. 고객센터에 문의해 주세요."),
    InvalidInput("입력 내용을 확인해 주세요."),
    ServiceUnavailable("서비스에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요."),
    InvalidResponse("요청을 처리하지 못했습니다. 입력 내용을 확인해 주세요."),
    Unknown("요청을 처리하지 못했습니다. 입력 내용을 확인해 주세요."),
}
