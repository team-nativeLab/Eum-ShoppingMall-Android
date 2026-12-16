package com.nativelap.eumshoppingmall.core.domain.auth

class LoginUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, password: String) = repository.login(email, password)
}
class RequestEmailVerificationUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String) = repository.requestEmailVerification(email)
}
class ConfirmEmailVerificationUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, code: String) = repository.confirmEmailVerification(email, code)
}
class SignupUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, name: String, password: String, phone: String?, verificationToken: String?, termsAgreed: Boolean, privacyAgreed: Boolean, marketingAgreed: Boolean?) = repository.signup(email, name, password, phone, verificationToken, termsAgreed, privacyAgreed, marketingAgreed)
}
class FindEmailUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(name: String, phone: String) = repository.findEmail(name, phone)
}
class RequestPasswordResetUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String) = repository.requestPasswordReset(email)
}
class ConfirmPasswordResetUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(email: String, code: String, newPassword: String) = repository.confirmPasswordReset(email, code, newPassword)
}
class GetLegalDocumentUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(type: LegalDocumentType) = repository.getLegalDocument(type)
}
class UpdateMarketingConsentUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke(agreed: Boolean) = repository.updateMarketingConsent(agreed)
}
class LogoutUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke() = repository.logout()
}
class RestoreSessionUseCase(private val repository: AuthRepository) {
    suspend operator fun invoke() = repository.restoreSession()
}
