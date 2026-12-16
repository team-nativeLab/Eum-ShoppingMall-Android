package com.nativelap.eumshoppingmall

import android.app.Application
import com.nativelap.eumshoppingmall.core.data.dataModule
import com.nativelap.eumshoppingmall.core.domain.auth.LoginUseCase
import com.nativelap.eumshoppingmall.core.network.networkModule
import com.nativelap.eumshoppingmall.core.session.AndroidSecureTokenStore
import com.nativelap.eumshoppingmall.core.session.SecureTokenStore
import com.nativelap.eumshoppingmall.feature.catalog.catalogFeatureModule
import com.nativelap.eumshoppingmall.feature.reviews.reviewsFeatureModule
import com.nativelap.eumshoppingmall.feature.startup.startupModule
import com.nativelap.eumshoppingmall.ui.auth.ApiLoginAuthenticator
import com.nativelap.eumshoppingmall.ui.auth.LoginAuthenticator
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module
import com.nativelap.eumshoppingmall.core.network.BuildConfig as NetworkBuildConfig

class EumShoppingMallApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@EumShoppingMallApplication)
            modules(
                networkModule(BuildConfig.API_BASE_URL, NetworkBuildConfig.ENABLE_NETWORK_LOGGING),
                dataModule,
                startupModule,
                catalogFeatureModule,
                reviewsFeatureModule,
                module {
                    single<SecureTokenStore> { AndroidSecureTokenStore(androidContext()) }
                    single<LoginAuthenticator> { ApiLoginAuthenticator(LoginUseCase(get())) }
                },
            )
        }
    }
}
