package com.nativelap.eumshoppingmall.feature.auth

import android.content.Context
import com.kakao.sdk.common.KakaoSdk
import com.nativelap.eumshoppingmall.core.domain.auth.ConfirmEmailVerificationUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.ConfirmPasswordResetUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.FindEmailUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.GetLegalDocumentUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.LoginUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.LogoutUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.RequestEmailVerificationUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.RequestPasswordResetUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.RestoreSessionUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.SignupUseCase
import com.nativelap.eumshoppingmall.core.domain.auth.UpdateMarketingConsentUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

fun initializeAuthSdk(context: Context, kakaoNativeAppKey: String) {
    if (kakaoNativeAppKey.isNotBlank()) KakaoSdk.init(context, kakaoNativeAppKey)
}

val authModule = module {
    factoryOf(::LoginUseCase)
    factoryOf(::RequestEmailVerificationUseCase)
    factoryOf(::ConfirmEmailVerificationUseCase)
    factoryOf(::SignupUseCase)
    factoryOf(::FindEmailUseCase)
    factoryOf(::RequestPasswordResetUseCase)
    factoryOf(::ConfirmPasswordResetUseCase)
    factoryOf(::GetLegalDocumentUseCase)
    factoryOf(::UpdateMarketingConsentUseCase)
    factoryOf(::LogoutUseCase)
    factoryOf(::RestoreSessionUseCase)
    viewModelOf(::AuthViewModel)
}
