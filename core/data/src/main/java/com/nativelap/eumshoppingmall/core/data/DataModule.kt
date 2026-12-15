package com.nativelap.eumshoppingmall.core.data

import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import org.koin.dsl.module

val dataModule = module {
    single<AppConfigRemoteDataSource> { AppConfigRemoteDataSourceImpl(get(), get()) }
    single<AppConfigRepository> { AppConfigRepositoryImpl(get()) }
}
