package com.nativelap.eumshoppingmall.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.DiscoveryUseCases
import com.nativelap.eumshoppingmall.core.domain.ProductQuery
import com.nativelap.eumshoppingmall.core.domain.ProductSort
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrand
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrandDetail
import com.nativelap.eumshoppingmall.core.model.DiscoveryCategory
import com.nativelap.eumshoppingmall.core.model.DiscoveryFacets
import com.nativelap.eumshoppingmall.core.model.DiscoveryProduct
import com.nativelap.eumshoppingmall.core.model.DiscoveryProductSuggestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CatalogLoadState<out T> {
    data object Loading : CatalogLoadState<Nothing>
    data class Content<T>(val value: T) : CatalogLoadState<T>
    data class Error(val message: String?) : CatalogLoadState<Nothing>
}

data class CatalogUiState(
    val categories: CatalogLoadState<List<DiscoveryCategory>> = CatalogLoadState.Loading,
    val products: CatalogLoadState<List<DiscoveryProduct>> = CatalogLoadState.Loading,
    val brands: CatalogLoadState<List<DiscoveryBrand>> = CatalogLoadState.Loading,
    val brandDetail: CatalogLoadState<DiscoveryBrandDetail>? = null,
    val facets: CatalogLoadState<DiscoveryFacets> = CatalogLoadState.Loading,
    val suggestions: CatalogLoadState<List<DiscoveryProductSuggestion>> = CatalogLoadState.Content(emptyList()),
    val recommendedKeywords: CatalogLoadState<List<String>> = CatalogLoadState.Loading,
    val recentSearchTerms: List<String> = emptyList(),
    val query: String = "",
    val collection: String? = null,
    val selectedCategoryId: Long? = null,
    val selectedBrands: List<String> = emptyList(),
    val selectedCertifications: List<String> = emptyList(),
    val minPrice: Long? = null,
    val maxPrice: Long? = null,
    val excludeSoldOut: Boolean = false,
    val certified: Boolean? = null,
    val sort: ProductSort = ProductSort.Recommended,
    val page: Int = 0,
    val canLoadMore: Boolean = false,
    val isLoadingMore: Boolean = false,
)

class CatalogViewModel(
    private val discovery: DiscoveryUseCases,
    private val searchHistory: CatalogSearchHistory,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CatalogUiState(recentSearchTerms = searchHistory.terms.value))
    val state: StateFlow<CatalogUiState> = mutableState.asStateFlow()
    private var queryJob: Job? = null
    private var productRequestId = 0L

    init {
        viewModelScope.launch {
            searchHistory.terms.collect { terms ->
                mutableState.value = mutableState.value.copy(recentSearchTerms = terms)
            }
        }
        loadCategories()
        loadBrands()
        loadRecommendedKeywords()
        loadProducts(reset = true)
    }

    fun onQueryChanged(query: String) {
        mutableState.value = mutableState.value.copy(query = query)
        queryJob?.cancel()
        queryJob = viewModelScope.launch {
            delay(300)
            loadSuggestions(query)
            loadProducts(reset = true)
            loadFacets()
        }
    }

    fun applyRoute(categoryId: Long?, query: String?, collection: String?) {
        mutableState.value = mutableState.value.copy(
            selectedCategoryId = categoryId,
            query = query.orEmpty(),
            collection = collection,
        )
        loadProducts(reset = true)
        loadFacets()
    }

    fun updateFilters(
        categoryId: Long? = mutableState.value.selectedCategoryId,
        brands: List<String> = mutableState.value.selectedBrands,
        certifications: List<String> = mutableState.value.selectedCertifications,
        minPrice: Long? = mutableState.value.minPrice,
        maxPrice: Long? = mutableState.value.maxPrice,
        excludeSoldOut: Boolean = mutableState.value.excludeSoldOut,
        certified: Boolean? = mutableState.value.certified,
        sort: ProductSort = mutableState.value.sort,
    ) {
        mutableState.value = mutableState.value.copy(
            selectedCategoryId = categoryId,
            selectedBrands = brands,
            selectedCertifications = certifications,
            minPrice = minPrice,
            maxPrice = maxPrice,
            excludeSoldOut = excludeSoldOut,
            certified = certified,
            sort = sort,
        )
        loadProducts(reset = true)
        loadFacets()
    }

    fun loadMore() {
        val current = mutableState.value
        if (!current.canLoadMore || current.isLoadingMore || current.products !is CatalogLoadState.Content) return
        loadProducts(reset = false)
    }

    fun retry() {
        loadProducts(reset = true)
        loadFacets()
    }

    fun retryCategories() = loadCategories()

    fun retryBrands() = loadBrands()

    fun retryFacets() = loadFacets()

    fun retryRecommendedKeywords() = loadRecommendedKeywords()

    fun retrySuggestions() = loadSuggestions(mutableState.value.query)

    fun recordSearchTerm(term: String) {
        searchHistory.add(term)
    }

    fun clearRecentSearchTerms() {
        searchHistory.clear()
    }

    fun loadBrandDetail(brandId: Long) = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(brandDetail = CatalogLoadState.Loading)
        when (val result = request { discovery.brand(brandId) }) {
            is CatalogLoadState.Content -> {
                mutableState.value = mutableState.value.copy(
                    brandDetail = result,
                    selectedBrands = listOf(result.value.brand.name),
                )
                loadProducts(reset = true)
            }

            is CatalogLoadState.Error -> mutableState.value = mutableState.value.copy(brandDetail = result)

            CatalogLoadState.Loading -> Unit
        }
    }

    private fun loadCategories() = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(categories = CatalogLoadState.Loading)
        mutableState.value = mutableState.value.copy(categories = request { discovery.categories() })
    }

    private fun loadBrands() = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(brands = CatalogLoadState.Loading)
        mutableState.value = mutableState.value.copy(brands = request { discovery.brands() })
    }

    private fun loadRecommendedKeywords() = viewModelScope.launch {
        mutableState.value = mutableState.value.copy(recommendedKeywords = CatalogLoadState.Loading)
        val result = request { discovery.recommendedKeywords() }
        mutableState.value = mutableState.value.copy(recommendedKeywords = result)
    }

    private fun loadSuggestions(query: String) = viewModelScope.launch {
        if (query.isBlank()) {
            mutableState.value = mutableState.value.copy(suggestions = CatalogLoadState.Content(emptyList()))
        } else {
            mutableState.value = mutableState.value.copy(suggestions = CatalogLoadState.Loading)
            when (val result = request { discovery.suggestions(query) }) {
                is CatalogLoadState.Content -> if (mutableState.value.query == query) {
                    mutableState.value = mutableState.value.copy(suggestions = result)
                }

                is CatalogLoadState.Error -> if (mutableState.value.query == query) {
                    mutableState.value = mutableState.value.copy(suggestions = result)
                }

                CatalogLoadState.Loading -> Unit
            }
        }
    }

    private fun loadFacets() = viewModelScope.launch {
        val current = mutableState.value
        mutableState.value = mutableState.value.copy(facets = CatalogLoadState.Loading)
        val result = request { discovery.facets(current.selectedCategoryId, current.query.ifBlank { null }) }
        if (mutableState.value.query == current.query && mutableState.value.selectedCategoryId == current.selectedCategoryId) {
            mutableState.value = mutableState.value.copy(facets = result)
        }
    }

    private fun loadProducts(reset: Boolean) = viewModelScope.launch {
        val requestId = ++productRequestId
        val current = mutableState.value
        val nextPage = if (reset) 0 else current.page + 1
        mutableState.value = mutableState.value.copy(
            products = if (reset) CatalogLoadState.Loading else current.products,
            isLoadingMore = !reset,
            canLoadMore = if (reset) false else current.canLoadMore,
            page = if (reset) -1 else current.page,
        )
        val result = request {
            discovery.products(
                ProductQuery(
                    categoryId = current.selectedCategoryId,
                    query = current.query.ifBlank { null },
                    brands = current.selectedBrands,
                    certifications = current.selectedCertifications,
                    minPrice = current.minPrice,
                    maxPrice = current.maxPrice,
                    excludeSoldOut = current.excludeSoldOut,
                    certified = current.certified,
                    sort = current.sort,
                    collection = current.collection,
                    page = nextPage,
                    size = 24,
                ),
            )
        }
        val latestState = mutableState.value
        if (
            requestId != productRequestId ||
            latestState.query != current.query ||
            latestState.selectedCategoryId != current.selectedCategoryId
        ) {
            return@launch
        }
        when (result) {
            is CatalogLoadState.Content -> {
                val previous = if (reset) emptyList() else (current.products as? CatalogLoadState.Content)?.value.orEmpty()
                mutableState.value = mutableState.value.copy(
                    products = CatalogLoadState.Content(previous + result.value.content),
                    page = result.value.page,
                    canLoadMore = result.value.page + 1 < result.value.totalPages,
                    isLoadingMore = false,
                )
            }

            is CatalogLoadState.Error -> mutableState.value = mutableState.value.copy(products = result, isLoadingMore = false)

            CatalogLoadState.Loading -> Unit
        }
    }

    private suspend fun <T> request(request: suspend () -> T): CatalogLoadState<T> = try {
        CatalogLoadState.Content(request())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        CatalogLoadState.Error(error.message)
    }
}
