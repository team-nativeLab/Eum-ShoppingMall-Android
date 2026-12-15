package com.nativelap.eumshoppingmall

import android.app.Application
import com.nativelap.eumshoppingmall.core.data.dataModule
import com.nativelap.eumshoppingmall.core.network.networkModule
import com.nativelap.eumshoppingmall.feature.catalog.catalogModule
import com.nativelap.eumshoppingmall.feature.events.eventsModule
import com.nativelap.eumshoppingmall.feature.home.homeModule
import com.nativelap.eumshoppingmall.feature.startup.startupModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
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
                homeModule,
                catalogModule,
                eventsModule,
            )
        }
    }
}
