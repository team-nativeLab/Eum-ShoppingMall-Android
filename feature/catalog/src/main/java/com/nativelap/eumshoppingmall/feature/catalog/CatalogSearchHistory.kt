package com.nativelap.eumshoppingmall.feature.catalog

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class CatalogSearchHistory {
    private val mutableTerms = MutableStateFlow<List<String>>(emptyList())
    val terms = mutableTerms.asStateFlow()

    fun add(term: String) {
        val normalizedTerm = term.trim()
        if (normalizedTerm.isBlank()) return
        mutableTerms.value = listOf(normalizedTerm) + mutableTerms.value.filterNot { it == normalizedTerm }
    }

    fun clear() {
        mutableTerms.value = emptyList()
    }
}
