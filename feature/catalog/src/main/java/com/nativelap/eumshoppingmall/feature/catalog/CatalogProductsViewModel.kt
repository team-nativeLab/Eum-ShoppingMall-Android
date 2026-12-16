package com.nativelap.eumshoppingmall.feature.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nativelap.eumshoppingmall.core.domain.catalog.GetProductsUseCase
import com.nativelap.eumshoppingmall.core.model.catalog.PagedResult
import com.nativelap.eumshoppingmall.core.model.catalog.ProductQuery
import com.nativelap.eumshoppingmall.core.model.catalog.ProductSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CatalogProductSectionState(
    val products: List<ProductSummary> = emptyList(),
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
)

data class CatalogHomeProductsState(
    val recommended: CatalogProductSectionState = CatalogProductSectionState(),
    val featured: CatalogProductSectionState = CatalogProductSectionState(),
    val today: CatalogProductSectionState = CatalogProductSectionState(),
    val discounted: CatalogProductSectionState = CatalogProductSectionState(),
) {
    val isLoading: Boolean get() = recommended.isLoading || featured.isLoading || today.isLoading || discounted.isLoading
    val hasError: Boolean get() = recommended.hasError || featured.hasError || today.hasError || discounted.hasError
}

data class CatalogProductListState(
    val query: ProductQuery? = null,
    val page: PagedResult<ProductSummary>? = null,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasError: Boolean = false,
    val hasMoreError: Boolean = false,
    val categoryNotMapped: Boolean = false,
) {
    val products: List<ProductSummary> get() = page?.items.orEmpty()
    val hasNext: Boolean get() = page?.hasNext == true
}

class CatalogProductsViewModel(
    private val getProducts: GetProductsUseCase,
) : ViewModel() {
    private val mutableHomeState = MutableStateFlow(CatalogHomeProductsState())
    val homeState: StateFlow<CatalogHomeProductsState> = mutableHomeState.asStateFlow()

    private val mutableListState = MutableStateFlow(CatalogProductListState())
    val listState: StateFlow<CatalogProductListState> = mutableListState.asStateFlow()

    private var homeLoaded = false
    private var listRequestJob: Job? = null
    private var listGeneration = 0L

    fun loadHome(force: Boolean = false) {
        if (homeLoaded && !force) return
        homeLoaded = true
        mutableHomeState.value = CatalogHomeProductsState(
            recommended = CatalogProductSectionState(isLoading = true),
            featured = CatalogProductSectionState(isLoading = true),
            today = CatalogProductSectionState(isLoading = true),
            discounted = CatalogProductSectionState(isLoading = true),
        )
        loadHomeSection(collection = null, update = { state, section -> state.copy(recommended = section) })
        loadHomeSection(collection = "featured", update = { state, section -> state.copy(featured = section) })
        loadHomeSection(collection = "today", update = { state, section -> state.copy(today = section) })
        loadHomeSection(collection = "discounted", update = { state, section -> state.copy(discounted = section) })
    }

    fun loadProducts(query: ProductQuery, force: Boolean = false) {
        val pageQuery = query.copy(page = 0)
        val current = mutableListState.value
        if (!force && current.query == pageQuery && current.page != null) return
        val generation = ++listGeneration
        listRequestJob?.cancel()
        mutableListState.value = CatalogProductListState(query = pageQuery, isLoading = true)
        listRequestJob = viewModelScope.launch {
            try {
                val page = getProducts(pageQuery)
                if (generation == listGeneration) {
                    mutableListState.value = CatalogProductListState(query = pageQuery, page = page)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == listGeneration) {
                    mutableListState.value = CatalogProductListState(query = pageQuery, hasError = true)
                }
            }
        }
    }

    fun loadUnmappedCategory() {
        listRequestJob?.cancel()
        listGeneration += 1
        mutableListState.value = CatalogProductListState(categoryNotMapped = true)
    }

    fun retryProducts() {
        mutableListState.value.query?.let { query -> loadProducts(query, force = true) }
    }

    fun loadNextPage() {
        val before = mutableListState.value
        val query = before.query ?: return
        val page = before.page ?: return
        if (!page.hasNext || before.isLoading || before.isLoadingMore || before.hasError) return
        val requestedPage = page.page + 1
        val generation = listGeneration
        mutableListState.value = before.copy(isLoadingMore = true, hasMoreError = false)
        viewModelScope.launch {
            try {
                val nextPage = getProducts(query.copy(page = requestedPage))
                if (generation != listGeneration) return@launch
                val latest = mutableListState.value
                val latestPage = latest.page ?: return@launch
                if (latest.query != query || latestPage.page != page.page) return@launch
                mutableListState.value = latest.copy(
                    page = nextPage.copy(
                        items = (latestPage.items + nextPage.items).distinctBy { product -> product.id },
                    ),
                    isLoadingMore = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == listGeneration) {
                    mutableListState.value = mutableListState.value.copy(isLoadingMore = false, hasMoreError = true)
                }
            }
        }
    }

    private fun loadHomeSection(
        collection: String?,
        update: (CatalogHomeProductsState, CatalogProductSectionState) -> CatalogHomeProductsState,
    ) {
        viewModelScope.launch {
            try {
                val page = getProducts(ProductQuery(collection = collection, page = 0, size = HOME_SECTION_PAGE_SIZE))
                mutableHomeState.value = update(mutableHomeState.value, CatalogProductSectionState(products = page.items))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableHomeState.value = update(mutableHomeState.value, CatalogProductSectionState(hasError = true))
            }
        }
    }

    private companion object {
        const val HOME_SECTION_PAGE_SIZE = 8
    }
}
