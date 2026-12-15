package com.nativelap.eumshoppingmall

import android.app.Application
import com.nativelap.eumshoppingmall.core.data.dataModule
import com.nativelap.eumshoppingmall.core.domain.SupportContentRepository
import com.nativelap.eumshoppingmall.core.model.ShippingPolicyDefaults
import com.nativelap.eumshoppingmall.core.model.ShippingPolicyLoadStatus
import com.nativelap.eumshoppingmall.core.network.networkModule
import com.nativelap.eumshoppingmall.feature.startup.startupModule
import com.nativelap.eumshoppingmall.feature.support.viewmodel.supportFeatureModule
import com.nativelap.eumshoppingmall.ui.events.eventsFeatureModule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import com.nativelap.eumshoppingmall.core.network.BuildConfig as NetworkBuildConfig

class EumShoppingMallApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    override fun onCreate() {
        super.onCreate()
        val koin = startKoin {
            androidContext(this@EumShoppingMallApplication)
            modules(
                networkModule(BuildConfig.API_BASE_URL, NetworkBuildConfig.ENABLE_NETWORK_LOGGING),
                dataModule,
                startupModule,
                supportFeatureModule,
                eventsFeatureModule,
            )
        }.koin
        applicationScope.launch {
            try {
                koin.get<SupportContentRepository>().getShippingPolicy()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ShippingPolicyDefaults.markError()
            }
        }
    }
}
