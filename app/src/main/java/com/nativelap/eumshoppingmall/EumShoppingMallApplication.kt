package com.nativelap.eumshoppingmall

import android.app.Application
import com.nativelap.eumshoppingmall.core.data.dataModule
import com.nativelap.eumshoppingmall.core.network.networkModule
import com.nativelap.eumshoppingmall.core.session.sessionModule
import com.nativelap.eumshoppingmall.feature.account.accountModule
import com.nativelap.eumshoppingmall.feature.auth.authModule
import com.nativelap.eumshoppingmall.feature.auth.initializeAuthSdk
import com.nativelap.eumshoppingmall.feature.catalog.catalogFeatureModule
import com.nativelap.eumshoppingmall.feature.catalog.catalogModule
import com.nativelap.eumshoppingmall.feature.events.eventsModule
import com.nativelap.eumshoppingmall.feature.home.homeModule
import com.nativelap.eumshoppingmall.feature.reviews.reviewsFeatureModule
import com.nativelap.eumshoppingmall.feature.startup.startupModule
import com.nativelap.eumshoppingmall.feature.support.viewmodel.supportFeatureModule
import com.nativelap.eumshoppingmall.ui.cart.viewmodel.cartModule
import com.nativelap.eumshoppingmall.ui.events.eventsFeatureModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import com.nativelap.eumshoppingmall.core.network.BuildConfig as NetworkBuildConfig

class EumShoppingMallApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initializeAuthSdk(this, BuildConfig.KAKAO_NATIVE_APP_KEY)
        startKoin {
            androidContext(this@EumShoppingMallApplication)
            modules(
                networkModule(BuildConfig.API_BASE_URL, NetworkBuildConfig.ENABLE_NETWORK_LOGGING),
                dataModule,
                startupModule,
                catalogFeatureModule,
                reviewsFeatureModule,
                homeModule,
                catalogModule,
                eventsModule,
                accountModule,
                sessionModule,
                authModule,
                supportFeatureModule,
                cartModule,
                eventsFeatureModule,
                module {
                    single<CoroutineScope>(named(PROCESS_SCOPE)) { CoroutineScope(SupervisorJob() + Dispatchers.IO) }
                },
            )
        }
    }
}

const val PROCESS_SCOPE = "processScope"
