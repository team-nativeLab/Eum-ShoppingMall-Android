package com.nativelap.eumshoppingmall.feature.account

import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeViewModel
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val accountModule = module {
    viewModel { AccountViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { AccountHomeViewModel(get()) }
}
