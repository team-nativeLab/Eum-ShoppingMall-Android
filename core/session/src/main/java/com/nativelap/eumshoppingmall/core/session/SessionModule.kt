package com.nativelap.eumshoppingmall.core.session

import android.content.Context
import org.koin.dsl.module

val sessionModule = module {
    single { AndroidSecureTokenStore(get<Context>()) }
    single<SecureTokenStore> { get<AndroidSecureTokenStore>() }
    single<SessionTokenProvider> { get<AndroidSecureTokenStore>() }
    single { SessionExpiredEventBus() }
}
