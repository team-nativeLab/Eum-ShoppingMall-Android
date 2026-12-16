package com.nativelap.eumshoppingmall.feature.events

import com.nativelap.eumshoppingmall.core.domain.GetDiscountPolicyUseCase
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val eventsModule = module {
    viewModelOf(::EventsViewModel)
    factory { GetDiscountPolicyUseCase(get()) }
    viewModel { com.nativelap.eumshoppingmall.ui.events.DiscountPolicyViewModel(get()) }
}
