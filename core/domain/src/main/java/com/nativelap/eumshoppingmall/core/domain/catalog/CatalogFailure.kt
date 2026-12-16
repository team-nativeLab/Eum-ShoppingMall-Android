package com.nativelap.eumshoppingmall.core.domain.catalog

sealed class CatalogFailure(message: String? = null) : Exception(message) {
    data object Unauthorized : CatalogFailure()
    data object Network : CatalogFailure()
    data object Unavailable : CatalogFailure()
}
