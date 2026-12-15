package com.nativelap.eumshoppingmall.feature.startup

import com.nativelap.eumshoppingmall.core.domain.AppConfigRepository
import com.nativelap.eumshoppingmall.core.domain.GetAppConfigUseCase
import com.nativelap.eumshoppingmall.feature.startup.viewmodel.StartupViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val startupModule = module {
    factory { GetAppConfigUseCase(get<AppConfigRepository>()) }
    viewModel { StartupViewModel(get()) }
}
