package com.nativelap.eumshoppingmall.core.network.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ApiLoginRequest(
    @SerialName("email") val email: String,
    @SerialName("password") val password: String,
    @SerialName("captchaToken") val captchaToken: String? = null,
)

@Serializable
data class ApiSocialLoginRequest(@SerialName("token") val token: String)

@Serializable
data class ApiSocialLoginResponse(
    @SerialName("signupRequired") val signupRequired: Boolean = false,
    @SerialName("accessToken") val accessToken: String? = null,
    @SerialName("expiresIn") val expiresIn: Long? = null,
    @SerialName("refreshToken") val refreshToken: String? = null,
    @SerialName("refreshTokenExpiresIn") val refreshTokenExpiresIn: Long? = null,
    @SerialName("signupToken") val signupToken: String? = null,
    @SerialName("provider") val provider: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("name") val name: String? = null,
)

@Serializable
data class ApiTokenPair(
    @SerialName("accessToken") val accessToken: String,
    @SerialName("expiresIn") val expiresIn: Long,
    @SerialName("refreshToken") val refreshToken: String,
    @SerialName("refreshTokenExpiresIn") val refreshTokenExpiresIn: Long,
)

@Serializable
data class ApiRefreshRequest(@SerialName("refreshToken") val refreshToken: String)

@Serializable
data class ApiSocialSignupRequest(
    @SerialName("signupToken") val signupToken: String,
    @SerialName("name") val name: String,
    @SerialName("phone") val phone: String? = null,
    @SerialName("termsAgreed") val termsAgreed: Boolean,
    @SerialName("privacyAgreed") val privacyAgreed: Boolean,
    @SerialName("marketingAgreed") val marketingAgreed: Boolean? = null,
)

@Serializable
data class ApiEmailRequest(
    @SerialName("email") val email: String,
    @SerialName("captchaToken") val captchaToken: String? = null,
)

@Serializable
data class ApiEmailCodeRequest(
    @SerialName("email") val email: String,
    @SerialName("code") val code: String,
    @SerialName("captchaToken") val captchaToken: String? = null,
)

@Serializable
data class ApiExpirationResponse(@SerialName("expiresAt") val expiresAt: String)

@Serializable
data class ApiEmailVerificationResponse(
    @SerialName("verificationToken") val verificationToken: String,
    @SerialName("expiresAt") val expiresAt: String,
)

@Serializable
data class ApiSignupRequest(
    @SerialName("email") val email: String,
    @SerialName("name") val name: String,
    @SerialName("password") val password: String,
    @SerialName("phone") val phone: String? = null,
    @SerialName("emailVerificationToken") val emailVerificationToken: String? = null,
    @SerialName("termsAgreed") val termsAgreed: Boolean,
    @SerialName("privacyAgreed") val privacyAgreed: Boolean,
    @SerialName("marketingAgreed") val marketingAgreed: Boolean? = null,
)

@Serializable
data class ApiSignupResponse(
    @SerialName("id") val id: Long? = null,
    @SerialName("email") val email: String,
    @SerialName("name") val name: String,
)

@Serializable
data class ApiFindEmailRequest(
    @SerialName("name") val name: String,
    @SerialName("phone") val phone: String,
)

@Serializable
data class ApiPasswordResetConfirmRequest(
    @SerialName("email") val email: String,
    @SerialName("code") val code: String,
    @SerialName("newPassword") val newPassword: String,
    @SerialName("captchaToken") val captchaToken: String? = null,
)

@Serializable
data class ApiLegalDocument(
    @SerialName("type") val type: String,
    @SerialName("version") val version: String,
    @SerialName("title") val title: String,
    @SerialName("effectiveAt") val effectiveAt: String,
    @SerialName("body") val body: String,
)

@Serializable
data class ApiMarketingConsentRequest(@SerialName("agreed") val agreed: Boolean)

@Serializable
data class ApiMarketingConsentResponse(
    @SerialName("agreed") val agreed: Boolean,
    @SerialName("changedAt") val changedAt: String,
)
