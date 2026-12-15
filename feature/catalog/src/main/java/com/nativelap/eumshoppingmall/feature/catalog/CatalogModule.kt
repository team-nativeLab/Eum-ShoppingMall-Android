package com.nativelap.eumshoppingmall.feature.catalog

import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val catalogModule = module {
    singleOf(::CatalogSearchHistory)
    viewModelOf(::CatalogViewModel)
}
