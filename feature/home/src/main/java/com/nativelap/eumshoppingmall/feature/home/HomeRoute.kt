package com.nativelap.eumshoppingmall.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.nativelap.eumshoppingmall.core.model.DiscoveryCategory
import com.nativelap.eumshoppingmall.core.model.DiscoveryProduct
import com.nativelap.eumshoppingmall.core.model.ProductCollection
import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import com.nativelap.eumshoppingmall.ui.home.HomeCategoryUiModel
import com.nativelap.eumshoppingmall.ui.home.HomeHeroActionId
import com.nativelap.eumshoppingmall.ui.home.HomeProductUiModel
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import org.koin.androidx.compose.koinViewModel
import java.text.NumberFormat
import java.util.Locale
import com.nativelap.eumshoppingmall.ui.home.HomeRoute as ExistingHomeRoute

@Composable
fun HomeRoute(
    onCategoryClick: (DiscoveryCategory) -> Unit,
    onProductClick: (DiscoveryProduct) -> Unit,
    onSearchClick: () -> Unit,
    onBrandClick: (com.nativelap.eumshoppingmall.core.model.DiscoveryBrand) -> Unit = {},
    onSeeProductsClick: (String) -> Unit = {},
    onEventsClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    onNavigationSelected: (MainNavigationTab) -> Unit = {},
    onQuickAddToCart: ((HomeProductUiModel) -> Unit)? = null,
    isFavoriteAllowed: Boolean = true,
    onFavoriteBlocked: () -> Unit = {},
    snackbarHostState: SnackbarHostState = SnackbarHostState(),
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val categoryById = (state.categories as? HomeLoadState.Content)?.value.orEmpty().associateBy { it.id.toString() }
    val productById = sequenceOf(
        state.featuredProducts,
        state.todayProducts,
        state.discountedProducts,
        state.recommendedProducts,
    ).flatMap { (it as? HomeLoadState.Content)?.value.orEmpty().asSequence() }.associateBy { it.id.toString() }
    val categories = (state.categories as? HomeLoadState.Content)?.value.orEmpty().map(DiscoveryCategory::toHomeCategory)
    val featured = (state.featuredProducts as? HomeLoadState.Content)?.value.orEmpty().map(DiscoveryProduct::toHomeProduct)
    val today = (state.todayProducts as? HomeLoadState.Content)?.value.orEmpty().map(DiscoveryProduct::toHomeProduct)
    val discounted = (state.discountedProducts as? HomeLoadState.Content)?.value.orEmpty().map(DiscoveryProduct::toHomeProduct)
    val recommended = (state.recommendedProducts as? HomeLoadState.Content)?.value.orEmpty().map(DiscoveryProduct::toHomeProduct)
    val featuredBrands = (state.featuredBrands as? HomeLoadState.Content)?.value.orEmpty()
    val home = (state.home as? HomeLoadState.Content)?.value
    val loadStates = listOf(
        state.home,
        state.categories,
        state.featuredProducts,
        state.todayProducts,
        state.discountedProducts,
        state.recommendedProducts,
        state.featuredBrands,
        state.popups,
    )
    val hasLoading = loadStates.any { it is HomeLoadState.Loading }
    Column(Modifier.fillMaxSize()) {
        if (shouldShowHomeStatusSlot(state)) {
            Column(
                Modifier.statusBarsPadding().padding(horizontal = EumSpacing.pageGutter),
                verticalArrangement = Arrangement.spacedBy(EumSpacing.x8),
            ) {
                if (hasLoading) {
                    Row(horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
                        CircularProgressIndicator()
                        Text("홈 정보를 불러오는 중입니다.")
                    }
                }
                if (state.home is HomeLoadState.Error) HomeRetryRow("홈", viewModel::retryHome)
                if (state.categories is HomeLoadState.Error) HomeRetryRow("카테고리", viewModel::retryCategories)
                if (state.featuredProducts is HomeLoadState.Error) HomeRetryRow("대표 상품", viewModel::retryFeaturedProducts)
                if (state.todayProducts is HomeLoadState.Error) HomeRetryRow("오늘의 상품", viewModel::retryTodayProducts)
                if (state.discountedProducts is HomeLoadState.Error) HomeRetryRow("할인 상품", viewModel::retryDiscountedProducts)
                if (state.recommendedProducts is HomeLoadState.Error) HomeRetryRow("추천 상품", viewModel::retryRecommendedProducts)
                if (state.featuredBrands is HomeLoadState.Error) HomeRetryRow("대표 브랜드", viewModel::retryFeaturedBrands)
                if (state.popups is HomeLoadState.Error) HomeRetryRow("팝업", viewModel::retryPopups)
            }
        }
        ExistingHomeRoute(
            categories = categories,
            recommendedProducts = recommended,
            todayProducts = today,
            discountProducts = discounted,
            bestSellerProducts = featured,
            featuredBrands = featuredBrands,
            onBrandClick = onBrandClick,
            selectedTab = MainNavigationTab.Home,
            onSearchFieldClick = onSearchClick,
            onCategoryClick = { model -> categoryById[model.id]?.let(onCategoryClick) },
            onProductClick = { model -> productById[model.id]?.let(onProductClick) },
            onHeroAction = { action ->
                if (action == HomeHeroActionId.BrowseProducts) onSeeProductsClick("all")
            },
            onMenuClick = onMenuClick,
            onServerDestinationClick = { destination ->
                when {
                    destination == "/discounts" -> onSeeProductsClick("discounted")

                    destination == "/search" -> onSearchClick()

                    destination == "/events" -> onEventsClick()

                    destination != null && destination.startsWith("/category/") -> {
                        val slug = destination.removePrefix("/category/")
                        if (slug.isNotBlank() && '/' !in slug && '\\' !in slug && '?' !in slug && '#' !in slug) {
                            (state.categories as? HomeLoadState.Content)?.value
                                ?.firstOrNull { it.slug == slug }
                                ?.let(onCategoryClick)
                        }
                    }
                }
            },
            onSeeProductsClick = { collection -> onSeeProductsClick(collection.apiValue) },
            onNavigationSelected = onNavigationSelected,
            onQuickAddToCart = onQuickAddToCart,
            isFavoriteAllowed = isFavoriteAllowed,
            onFavoriteBlocked = onFavoriteBlocked,
            snackbarHostState = snackbarHostState,
            serverBanners = home?.banners.orEmpty(),
            serverHeroSlides = home?.heroSlides.orEmpty(),
            serverPromoBanners = home?.promoBanners.orEmpty(),
            serverServiceBenefits = home?.serviceBenefits.orEmpty(),
            serverNewProducts = home?.newProducts.orEmpty().map(DiscoveryProduct::toHomeProduct),
            serverFeaturedProducts = home?.featuredProducts.orEmpty().map(DiscoveryProduct::toHomeProduct),
        )
    }
    state.popup?.let { popup ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = viewModel::dismissPopup,
            title = { Text(popup.title) },
            text = {
                Column {
                    com.nativelap.eumshoppingmall.ui.theme.EumRemoteImage(
                        popup.imageUrl,
                        popup.title,
                        Modifier.padding(bottom = EumSpacing.x8),
                    )
                    Text(popup.body.orEmpty())
                }
            },
            confirmButton = { androidx.compose.material3.TextButton(onClick = viewModel::dismissPopup) { Text("닫기") } },
        )
    }
}

internal fun shouldShowHomeStatusSlot(state: HomeUiState): Boolean = listOf(
    state.home,
    state.categories,
    state.featuredProducts,
    state.todayProducts,
    state.discountedProducts,
    state.recommendedProducts,
    state.featuredBrands,
    state.popups,
).any { it is HomeLoadState.Loading || it is HomeLoadState.Error }

@Composable
private fun HomeRetryRow(label: String, onRetry: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
        Text("$label 정보를 불러오지 못했습니다.")
        Button(onClick = onRetry) { Text("다시 시도") }
    }
}

private fun DiscoveryCategory.toHomeCategory() = HomeCategoryUiModel(
    id = id.toString(),
    name = name,
    slug = slug,
    iconResId = com.nativelap.eumshoppingmall.feature.home.R.drawable.ic_layout_grid,
)

private fun DiscoveryProduct.toHomeProduct() = HomeProductUiModel(
    id = id.toString(),
    name = name,
    priceLabel = price?.let(::formatPrice).takeIf { priceVisible != false },
    ratingLabel = rating?.let { String.format(Locale.KOREA, "%.1f", it) },
    ratingValue = rating?.toFloat(),
    originalPriceLabel = listPrice?.let(::formatPrice),
    imageUrl = imageUrl,
    imageDescription = name,
    isSoldOut = soldOut == true || status == "SOLD_OUT",
    isPriceUndisclosed = priceVisible == false,
    bestRank = null,
    categoryId = categoryId?.toString(),
    unitPriceWon = price,
    hasOptions = optionRequired,
)

private fun formatPrice(price: Long): String = NumberFormat.getNumberInstance(Locale.KOREA).format(price) + "원"

private val ProductCollection.apiValue: String
    get() = when (this) {
        ProductCollection.All -> "all"
        ProductCollection.Featured -> "featured"
        ProductCollection.Today -> "today"
        ProductCollection.Discounted -> "discounted"
        ProductCollection.Recommended -> "recommended"
    }
