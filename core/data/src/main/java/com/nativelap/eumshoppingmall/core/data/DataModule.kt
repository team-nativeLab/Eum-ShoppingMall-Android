package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.domain.DiscoveryUseCases
import org.koin.dsl.module

val dataModule = module {
    single<AppConfigRemoteDataSource> { AppConfigRemoteDataSourceImpl(get(), get()) }
    single<AppConfigRepository> { AppConfigRepositoryImpl(get()) }
    single<DiscoveryRemoteDataSource> { DiscoveryRemoteDataSourceImpl(get(), get()) }
    single<com.nativelap.eumshoppingmall.core.domain.DiscoveryRepository> { DiscoveryRepositoryImpl(get()) }
    single { DiscoveryUseCases(get()) }
}
