package com.nativelap.eumshoppingmall.feature.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.nativelap.eumshoppingmall.core.domain.ProductSort
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrand
import com.nativelap.eumshoppingmall.core.model.DiscoveryCategory
import com.nativelap.eumshoppingmall.core.model.DiscoveryProduct
import com.nativelap.eumshoppingmall.ui.catalog.CATALOG_ALL_CATEGORY_ID
import com.nativelap.eumshoppingmall.ui.catalog.CatalogBrandDetailEvent
import com.nativelap.eumshoppingmall.ui.catalog.CatalogBrandDetailScreen
import com.nativelap.eumshoppingmall.ui.catalog.CatalogBrandDetailUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogBrandListEvent
import com.nativelap.eumshoppingmall.ui.catalog.CatalogBrandListScreen
import com.nativelap.eumshoppingmall.ui.catalog.CatalogBrandListUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogBrandUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogCategoryChipUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogCategoryEvent
import com.nativelap.eumshoppingmall.ui.catalog.CatalogCategoryScreen
import com.nativelap.eumshoppingmall.ui.catalog.CatalogCategoryScreenUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogCategoryUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogPriceUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogProductListEvent
import com.nativelap.eumshoppingmall.ui.catalog.CatalogProductListScreen
import com.nativelap.eumshoppingmall.ui.catalog.CatalogProductListUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogProductUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogSearchEvent
import com.nativelap.eumshoppingmall.ui.catalog.CatalogSearchResultsEvent
import com.nativelap.eumshoppingmall.ui.catalog.CatalogSearchResultsScreen
import com.nativelap.eumshoppingmall.ui.catalog.CatalogSearchResultsUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogSearchScreen
import com.nativelap.eumshoppingmall.ui.catalog.CatalogSearchUiModel
import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.util.Locale

enum class CatalogEntryMode { Categories, Search, ProductList, SearchResults }

@Composable
fun CatalogRoute(
    initialCategoryId: Long? = null,
    initialQuery: String? = null,
    initialCollection: String? = null,
    mode: CatalogEntryMode = if (initialQuery != null) {
        CatalogEntryMode.SearchResults
    } else if (initialCategoryId != null || initialCollection != null) {
        CatalogEntryMode.ProductList
    } else {
        CatalogEntryMode.Categories
    },
    onCategoryClick: (DiscoveryCategory) -> Unit,
    onBrandClick: (DiscoveryBrand) -> Unit,
    onProductClick: (DiscoveryProduct) -> Unit,
    onSearchClick: () -> Unit = {},
    onSearchSubmit: (String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    onViewAllClick: () -> Unit = {},
    cartItemCount: Int = 0,
    selectedTab: MainNavigationTab = if (mode == CatalogEntryMode.Search || mode == CatalogEntryMode.SearchResults) MainNavigationTab.Search else MainNavigationTab.Categories,
    onTabSelected: (MainNavigationTab) -> Unit = {},
    onQuickAddToCart: ((DiscoveryProduct) -> Unit)? = null,
    isFavorite: (String) -> Boolean = { false },
    onFavoriteToggled: (String) -> Unit = {},
    onQuickAddRejected: () -> Unit = {},
    onPopularSearchClick: () -> Unit = {},
    onInquiryClick: () -> Unit = {},
    viewModel: CatalogViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var showFilters by rememberSaveable { mutableStateOf(false) }
    var listLayout by rememberSaveable { mutableStateOf(false) }
    var minimumPrice by rememberSaveable { mutableStateOf("") }
    var maximumPrice by rememberSaveable { mutableStateOf("") }
    var sortIndex by rememberSaveable { mutableStateOf(0) }
    var brandModeSelected by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialCategoryId, initialQuery, initialCollection) {
        viewModel.applyRoute(initialCategoryId, initialQuery, initialCollection)
    }
    val categories = (state.categories as? CatalogLoadState.Content)?.value.orEmpty()
    val brands = (state.brands as? CatalogLoadState.Content)?.value.orEmpty()
    val products = (state.products as? CatalogLoadState.Content)?.value.orEmpty()
    val productsById = products.associateBy { it.id.toString() }
    val brandsById = brands.associateBy { it.id.toString() }
    val categoriesById = categories.associateBy { it.id.toString() }
    val productUiModels = products.map { product -> product.toCatalogUiModel(isFavorite(product.id.toString())) }

    when {
        mode == CatalogEntryMode.Categories -> {
            if (state.categories is CatalogLoadState.Loading || state.brands is CatalogLoadState.Loading) {
                CircularProgressIndicator(Modifier.padding(EumSpacing.pageGutter))
            } else {
                if (state.categories is CatalogLoadState.Error) CatalogRetry("카테고리를 불러오지 못했습니다.", viewModel::retryCategories)
                if (state.brands is CatalogLoadState.Error) CatalogRetry("브랜드를 불러오지 못했습니다.", viewModel::retryBrands)
                CatalogCategoryScreen(
                    uiModel = CatalogCategoryScreenUiModel(
                        brandModeSelected = brandModeSelected,
                        categories = categories.map { category ->
                            CatalogCategoryUiModel(
                                id = category.id.toString(),
                                name = category.name,
                                slug = category.slug,
                                labelResId = com.nativelap.eumshoppingmall.feature.catalog.R.string.common_categories,
                                iconResId = com.nativelap.eumshoppingmall.feature.catalog.R.drawable.ic_layout_grid,
                            )
                        },
                        brands = brands.map(DiscoveryBrand::toCatalogUiModel),
                    ),
                    selectedBottomItem = selectedTab,
                    onBottomItemSelected = onTabSelected,
                    cartItemCount = cartItemCount,
                    onEvent = { event ->
                        when (event) {
                            CatalogCategoryEvent.MenuClicked -> onMenuClick()
                            CatalogCategoryEvent.SearchClicked -> onSearchClick()
                            CatalogCategoryEvent.ViewAllClicked -> onViewAllClick()
                            is CatalogCategoryEvent.ModeSelected -> brandModeSelected = event.brandMode
                            is CatalogCategoryEvent.CategorySelected -> categoriesById[event.categoryId]?.let(onCategoryClick)
                            is CatalogCategoryEvent.BrandSelected -> brandsById[event.brandId]?.let(onBrandClick)
                        }
                    },
                )
            }
        }

        mode == CatalogEntryMode.Search -> {
            val keywords = (state.recommendedKeywords as? CatalogLoadState.Content)?.value.orEmpty()
            CatalogSearchScreen(
                uiModel = CatalogSearchUiModel(query = state.query, recentTerms = state.recentSearchTerms, popularTerms = keywords),
                selectedBottomItem = selectedTab,
                onBottomItemSelected = onTabSelected,
                cartItemCount = cartItemCount,
                onEvent = { event ->
                    when (event) {
                        is CatalogSearchEvent.QueryChanged -> viewModel.onQueryChanged(event.query)

                        CatalogSearchEvent.SearchSubmitted -> {
                            viewModel.recordSearchTerm(state.query)
                            onSearchSubmit(state.query)
                        }

                        CatalogSearchEvent.Cancelled -> onBackClick()

                        CatalogSearchEvent.MenuClicked -> onMenuClick()

                        is CatalogSearchEvent.PopularTermSelected -> {
                            viewModel.recordSearchTerm(event.term)
                            onSearchSubmit(event.term)
                        }

                        is CatalogSearchEvent.RecentTermSelected -> {
                            viewModel.recordSearchTerm(event.term)
                            onSearchSubmit(event.term)
                        }

                        CatalogSearchEvent.ClearRecentTerms -> viewModel.clearRecentSearchTerms()
                    }
                },
            )
            when (val suggestions = state.suggestions) {
                CatalogLoadState.Loading -> if (state.query.isNotBlank()) CircularProgressIndicator(Modifier.padding(EumSpacing.pageGutter))

                is CatalogLoadState.Error -> if (state.query.isNotBlank()) CatalogRetry("추천 검색어를 불러오지 못했습니다.", viewModel::retrySuggestions)

                is CatalogLoadState.Content -> if (state.query.isNotBlank() && suggestions.value.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
                        suggestions.value.forEach { suggestion ->
                            TextButton(onClick = {
                                viewModel.recordSearchTerm(suggestion.name)
                                onSearchSubmit(suggestion.name)
                            }) { Text(suggestion.name) }
                        }
                    }
                }
            }
            when (state.recommendedKeywords) {
                CatalogLoadState.Loading -> CircularProgressIndicator(Modifier.padding(EumSpacing.pageGutter))
                is CatalogLoadState.Error -> CatalogRetry("추천 검색어를 불러오지 못했습니다.", viewModel::retryRecommendedKeywords)
                is CatalogLoadState.Content -> Unit
            }
        }

        mode == CatalogEntryMode.SearchResults -> {
            val facets = (state.facets as? CatalogLoadState.Content)?.value
            val resultFilters = facets?.categories.orEmpty().map { it.label }
            if (state.facets is CatalogLoadState.Error) CatalogRetry("필터 수를 불러오지 못했습니다.", viewModel::retryFacets)
            CatalogSearchResultsScreen(
                uiModel = CatalogSearchResultsUiModel(
                    query = state.query,
                    filters = listOf("전체") + resultFilters,
                    selectedFilter = state.selectedCategoryId?.let { id -> facets?.categories?.firstOrNull { it.categoryId == id }?.label } ?: "전체",
                    resultCount = facets?.keywordTotalCount?.toInt() ?: productUiModels.size,
                    sortLabel = state.sort.toKoreanLabel(),
                    products = productUiModels,
                    isListLayout = listLayout,
                    isLoading = state.products is CatalogLoadState.Loading,
                    loadFailed = state.products is CatalogLoadState.Error,
                    isLoadingMore = state.isLoadingMore,
                    hasNextPage = state.canLoadMore,
                ),
                selectedBottomItem = selectedTab,
                onBottomItemSelected = onTabSelected,
                cartItemCount = cartItemCount,
                showQuickCart = onQuickAddToCart != null,
                hasMoreProducts = state.canLoadMore,
                onEvent = { event ->
                    when (event) {
                        CatalogSearchResultsEvent.BackClicked, CatalogSearchResultsEvent.Cancelled -> onBackClick()

                        is CatalogSearchResultsEvent.QueryChanged -> viewModel.onQueryChanged(event.query)

                        CatalogSearchResultsEvent.SearchSubmitted -> {
                            viewModel.recordSearchTerm(state.query)
                            onSearchSubmit(state.query)
                        }

                        is CatalogSearchResultsEvent.FilterSelected -> {
                            val category = facets?.categories?.firstOrNull { it.label == event.filter }
                            viewModel.updateFilters(categoryId = category?.categoryId)
                        }

                        CatalogSearchResultsEvent.SortClicked -> viewModel.updateFilters(sort = nextSort(state.sort))

                        CatalogSearchResultsEvent.FilterClicked -> showFilters = true

                        CatalogSearchResultsEvent.LayoutToggled -> listLayout = !listLayout

                        is CatalogSearchResultsEvent.ProductSelected -> productsById[event.productId]?.let(onProductClick)

                        is CatalogSearchResultsEvent.QuickCartClicked -> productsById[event.productId]?.let { product ->
                            if (onQuickAddToCart == null) onQuickAddRejected() else onQuickAddToCart(product)
                        }

                        is CatalogSearchResultsEvent.FavoriteToggled -> onFavoriteToggled(event.productId)

                        CatalogSearchResultsEvent.PopularSearchClicked -> onPopularSearchClick()

                        CatalogSearchResultsEvent.PriceInquiryClicked -> onInquiryClick()

                        CatalogSearchResultsEvent.LoadMoreClicked -> viewModel.loadMore()

                        CatalogSearchResultsEvent.RetryClicked -> viewModel.retry()
                    }
                },
            )
        }

        else -> {
            val facet = (state.facets as? CatalogLoadState.Content)?.value
            val categoryChips = listOf(CatalogCategoryChipUiModel(CATALOG_ALL_CATEGORY_ID, "전체", facet?.totalCount?.toInt())) +
                categories.map { category ->
                    CatalogCategoryChipUiModel(
                        id = category.id.toString(),
                        label = category.name,
                        count = facet?.categories?.firstOrNull { it.categoryId == category.id }?.count?.toInt(),
                    )
                }
            CatalogProductListScreen(
                uiModel = CatalogProductListUiModel(
                    title = when (initialCollection) {
                        "today" -> "오늘의 상품"
                        "discounted" -> "할인 상품"
                        "featured" -> "베스트 상품"
                        else -> categoriesById[initialCategoryId?.toString()]?.name ?: "전체 상품"
                    },
                    categoryChips = categoryChips,
                    selectedCategoryId = state.selectedCategoryId?.toString() ?: CATALOG_ALL_CATEGORY_ID,
                    resultCountLabel = facet?.totalCount?.let { "${it}개 상품" },
                    sortLabel = state.sort.toKoreanLabel(),
                    products = productUiModels,
                    isListLayout = listLayout,
                    isLoading = state.products is CatalogLoadState.Loading,
                    loadFailed = state.products is CatalogLoadState.Error,
                ),
                selectedBottomItem = selectedTab,
                onBottomItemSelected = onTabSelected,
                cartItemCount = cartItemCount,
                showQuickCart = onQuickAddToCart != null,
                hasMoreProducts = state.canLoadMore,
                onEvent = { event ->
                    when (event) {
                        CatalogProductListEvent.BackClicked -> onBackClick()

                        CatalogProductListEvent.SearchClicked -> onSearchClick()

                        is CatalogProductListEvent.CategorySelected -> viewModel.updateFilters(
                            categoryId = event.categoryId.toLongOrNull(),
                        )

                        CatalogProductListEvent.SortClicked -> viewModel.updateFilters(sort = nextSort(state.sort))

                        CatalogProductListEvent.FilterClicked -> showFilters = true

                        CatalogProductListEvent.LayoutToggled -> listLayout = !listLayout

                        is CatalogProductListEvent.ProductSelected -> productsById[event.productId]?.let(onProductClick)

                        is CatalogProductListEvent.QuickCartClicked -> productsById[event.productId]?.let { product ->
                            if (onQuickAddToCart == null) onQuickAddRejected() else onQuickAddToCart(product)
                        }

                        is CatalogProductListEvent.FavoriteToggled -> onFavoriteToggled(event.productId)

                        CatalogProductListEvent.LoadMoreClicked -> viewModel.loadMore()

                        CatalogProductListEvent.FiltersResetClicked -> {
                            minimumPrice = ""
                            maximumPrice = ""
                            viewModel.updateFilters(
                                categoryId = null,
                                brands = emptyList(),
                                certifications = emptyList(),
                                minPrice = null,
                                maxPrice = null,
                                certified = null,
                                excludeSoldOut = false,
                                sort = ProductSort.Recommended,
                            )
                        }

                        CatalogProductListEvent.RetryClicked -> viewModel.retry()
                    }
                },
            )
        }
    }
    if (showFilters) {
        CatalogFiltersDialog(
            state = state,
            minimumPrice = minimumPrice,
            maximumPrice = maximumPrice,
            onMinimumPrice = { minimumPrice = it.filter(Char::isDigit) },
            onMaximumPrice = { maximumPrice = it.filter(Char::isDigit) },
            onRetryFacets = viewModel::retryFacets,
            onToggleBrand = { brand, enabled ->
                val selections = state.selectedBrands.toMutableSet().apply { if (enabled) add(brand) else remove(brand) }
                viewModel.updateFilters(brands = selections.toList())
            },
            onToggleCertification = { certification, enabled ->
                val selections = state.selectedCertifications.toMutableSet().apply { if (enabled) add(certification) else remove(certification) }
                viewModel.updateFilters(certifications = selections.toList())
            },
            onToggleCertified = { enabled -> viewModel.updateFilters(certified = enabled.takeIf { it }) },
            onToggleSoldOut = { enabled -> viewModel.updateFilters(excludeSoldOut = enabled) },
            onApply = {
                viewModel.updateFilters(minPrice = minimumPrice.toLongOrNull(), maxPrice = maximumPrice.toLongOrNull())
                showFilters = false
            },
            onDismiss = { showFilters = false },
        )
    }
}

@Composable
private fun CatalogRetry(message: String, onRetry: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
        Text(message)
        Button(onClick = onRetry) { Text("다시 시도") }
    }
}

@Composable
private fun CatalogFiltersDialog(
    state: CatalogUiState,
    minimumPrice: String,
    maximumPrice: String,
    onMinimumPrice: (String) -> Unit,
    onMaximumPrice: (String) -> Unit,
    onRetryFacets: () -> Unit,
    onToggleBrand: (String, Boolean) -> Unit,
    onToggleCertification: (String, Boolean) -> Unit,
    onToggleCertified: (Boolean) -> Unit,
    onToggleSoldOut: (Boolean) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val facets = (state.facets as? CatalogLoadState.Content)?.value
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("필터") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
                when (state.facets) {
                    CatalogLoadState.Loading -> CircularProgressIndicator()
                    is CatalogLoadState.Error -> CatalogRetry("필터를 불러오지 못했습니다.", onRetryFacets)
                    is CatalogLoadState.Content -> Unit
                }
                OutlinedTextField(minimumPrice, onMinimumPrice, label = { Text("최저가") })
                OutlinedTextField(maximumPrice, onMaximumPrice, label = { Text("최고가") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(state.certified == true, onToggleCertified)
                    Text("인증 상품만")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(state.excludeSoldOut, onToggleSoldOut)
                    Text("품절 상품 제외")
                }
                facets?.brands.orEmpty().forEach { brand ->
                    Row {
                        Checkbox(brand.name in state.selectedBrands, { onToggleBrand(brand.name, it) })
                        Text("${brand.label} ${brand.count}")
                    }
                }
                facets?.certifications.orEmpty().forEach { certification ->
                    Row {
                        Checkbox(certification.value in state.selectedCertifications, { onToggleCertification(certification.value, it) })
                        Text("${certification.label} ${certification.count}")
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onApply) { Text("적용") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("닫기") } },
    )
}

@Composable
fun CatalogBrandDetailRoute(
    brandId: Long,
    onProductClick: (DiscoveryProduct) -> Unit,
    onBackClick: () -> Unit = {},
    isFavorite: (String) -> Boolean = { false },
    onFavoriteToggled: (String) -> Unit = {},
    viewModel: CatalogViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(brandId) { viewModel.loadBrandDetail(brandId) }
    val detail = (state.brandDetail as? CatalogLoadState.Content)?.value
    when {
        state.brandDetail is CatalogLoadState.Loading || state.brandDetail == null -> CircularProgressIndicator()

        state.brandDetail is CatalogLoadState.Error -> CatalogRetry("브랜드를 불러오지 못했습니다.") { viewModel.loadBrandDetail(brandId) }

        detail != null -> {
            val products = (state.products as? CatalogLoadState.Content)?.value.orEmpty()
            val brandModel = detail.brand.toCatalogUiModel()
            val uiModel = CatalogBrandDetailUiModel(
                brand = brandModel,
                description = detail.description.orEmpty(),
                products = products.map { product -> product.toCatalogUiModel(isFavorite(product.id.toString())) },
                sortLabel = state.sort.toKoreanLabel(),
            )
            CatalogBrandDetailScreen(uiModel, onEvent = { event ->
                when (event) {
                    CatalogBrandDetailEvent.BackClicked -> onBackClick()
                    is CatalogBrandDetailEvent.ProductSelected -> products.firstOrNull { it.id.toString() == event.productId }?.let(onProductClick)
                    is CatalogBrandDetailEvent.FavoriteToggled -> onFavoriteToggled(event.productId)
                    CatalogBrandDetailEvent.SortClicked -> viewModel.updateFilters(sort = nextSort(state.sort))
                    is CatalogBrandDetailEvent.CategorySelected -> event.category.toLongOrNull()?.let { viewModel.updateFilters(categoryId = it) }
                    else -> Unit
                }
            })
        }
    }
}

private fun DiscoveryProduct.toCatalogUiModel(isFavorite: Boolean = false) = CatalogProductUiModel(
    id = id.toString(),
    name = name,
    price = when {
        priceVisible == false -> CatalogPriceUiModel.Undisclosed

        price != null -> price?.let { currentPrice ->
            CatalogPriceUiModel.Available(
                currentLabel = formatPrice(currentPrice),
                originalLabel = listPrice?.takeIf { it > currentPrice }?.let(::formatPrice),
                unitPriceWon = currentPrice,
            )
        } ?: CatalogPriceUiModel.Unknown

        else -> CatalogPriceUiModel.Unknown
    },
    imageUrl = imageUrl,
    imageDescription = name,
    isFavorite = isFavorite,
    ratingValue = rating?.toFloat(),
    ratingLabel = rating?.let { String.format(Locale.KOREA, "%.1f", it) },
    reviewCountLabel = reviewCount?.let { "${it}개 리뷰" },
    isSoldOut = soldOut == true || status == "SOLD_OUT",
    categoryId = categoryId?.toString(),
    hasOptions = optionRequired,
    brandId = brandId?.toString(),
    brandName = brandName,
)

private fun DiscoveryBrand.toCatalogUiModel() = CatalogBrandUiModel(
    id = id.toString(),
    name = name,
    productCountLabel = productCount?.let { "${it}개 상품" }.orEmpty(),
    imageDescription = name,
    imageUrl = logoUrl,
    productCount = productCount?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt() ?: 0,
)

private fun DiscoveryCategory.toCatalogUiModel() = CatalogCategoryUiModel(
    id = id.toString(),
    name = name,
    slug = slug,
    labelResId = com.nativelap.eumshoppingmall.feature.catalog.R.string.common_categories,
    iconResId = com.nativelap.eumshoppingmall.feature.catalog.R.drawable.ic_layout_grid,
)

private fun formatPrice(price: Long): String = NumberFormat.getNumberInstance(Locale.KOREA).format(price) + "원"

private fun ProductSort.toKoreanLabel(): String = when (this) {
    ProductSort.Recommended -> "추천순"
    ProductSort.Popular -> "인기순"
    ProductSort.Newest -> "최신순"
    ProductSort.PriceAscending -> "낮은 가격순"
    ProductSort.PriceDescending -> "높은 가격순"
}

private fun nextSort(sort: ProductSort): ProductSort = when (sort) {
    ProductSort.Recommended -> ProductSort.Popular
    ProductSort.Popular -> ProductSort.Newest
    ProductSort.Newest -> ProductSort.PriceAscending
    ProductSort.PriceAscending -> ProductSort.PriceDescending
    ProductSort.PriceDescending -> ProductSort.Recommended
}
