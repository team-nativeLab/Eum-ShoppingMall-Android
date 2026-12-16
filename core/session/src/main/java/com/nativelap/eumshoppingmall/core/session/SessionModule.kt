package com.nativelap.eumshoppingmall.core.session

import android.content.Context
import org.koin.dsl.module

val sessionModule = module {
    single { AndroidKeystoreTokenStore(get<Context>()) }
    single<SecureTokenStore> { get<AndroidKeystoreTokenStore>() }
    single<SessionTokenProvider> { get<AndroidKeystoreTokenStore>() }
    single { SessionExpiredEventBus() }
}
