package com.nativelap.eumshoppingmall.feature.events

import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val eventsModule = module { viewModelOf(::EventsViewModel) }
