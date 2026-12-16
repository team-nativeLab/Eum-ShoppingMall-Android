package com.nativelap.eumshoppingmall

import android.app.Application
import com.kakao.sdk.common.KakaoSdk
import com.nativelap.eumshoppingmall.core.data.dataModule
import com.nativelap.eumshoppingmall.core.network.networkModule
import com.nativelap.eumshoppingmall.core.session.AndroidSecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus
import com.nativelap.eumshoppingmall.core.session.SessionRefreshHandler
import com.nativelap.eumshoppingmall.core.session.SessionTokenProvider
import com.nativelap.eumshoppingmall.feature.account.accountModule
import com.nativelap.eumshoppingmall.feature.catalog.catalogModule
import com.nativelap.eumshoppingmall.feature.events.eventsModule
import com.nativelap.eumshoppingmall.feature.home.homeModule
import com.nativelap.eumshoppingmall.feature.startup.startupModule
import com.nativelap.eumshoppingmall.feature.support.viewmodel.supportFeatureModule
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.cartModule
import com.nativelap.eumshoppingmall.ui.events.eventsFeatureModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import com.nativelap.eumshoppingmall.core.network.BuildConfig as NetworkBuildConfig

class EumShoppingMallApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.KAKAO_NATIVE_APP_KEY.isNotBlank()) {
            KakaoSdk.init(this, BuildConfig.KAKAO_NATIVE_APP_KEY)
        }
        startKoin {
            androidContext(this@EumShoppingMallApplication)
            modules(
                networkModule(BuildConfig.API_BASE_URL, NetworkBuildConfig.ENABLE_NETWORK_LOGGING),
                dataModule,
                startupModule,
                homeModule,
                catalogModule,
                eventsModule,
                accountModule,
                supportFeatureModule,
                cartModule,
                eventsFeatureModule,
                org.koin.dsl.module {
                    single { AndroidSecureTokenStore(get()) }
                    single { SessionExpiredEventBus() }
                    single<SecureTokenStore> { get<AndroidSecureTokenStore>() }
                    single<SessionTokenProvider> { get<AndroidSecureTokenStore>() }
                    single<SessionRefreshHandler> { SessionRefreshHandler { get<com.nativelap.eumshoppingmall.core.domain.AppAuthRepository>().refreshSession() } }
                },
            )
        }
    }
}
