package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.domain.SupportContentRepository
import org.koin.dsl.module

val dataModule = module {
    single<AppConfigRemoteDataSource> { AppConfigRemoteDataSourceImpl(get(), get()) }
    single<AppConfigRepository> { AppConfigRepositoryImpl(get()) }
    single<SupportContentRemoteDataSource> { SupportContentRemoteDataSourceImpl(get(), get()) }
    single<SupportContentRepository> { SupportContentRepositoryImpl(get()) }
}
