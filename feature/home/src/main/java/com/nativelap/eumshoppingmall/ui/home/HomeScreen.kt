package com.nativelap.eumshoppingmall.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nativelap.eumshoppingmall.core.model.DiscoveryBanner
import com.nativelap.eumshoppingmall.core.model.DiscoveryBrand
import com.nativelap.eumshoppingmall.core.model.DiscoveryHeroSlide
import com.nativelap.eumshoppingmall.core.model.DiscoveryPromoBanner
import com.nativelap.eumshoppingmall.core.model.DiscoveryServiceBenefit
import com.nativelap.eumshoppingmall.core.model.ProductCollection
import com.nativelap.eumshoppingmall.feature.home.R
import com.nativelap.eumshoppingmall.ui.common.EumSnackbarHost
import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import com.nativelap.eumshoppingmall.ui.home.components.HomeBottomNavigation
import com.nativelap.eumshoppingmall.ui.home.components.HomeCategoryRow
import com.nativelap.eumshoppingmall.ui.home.components.HomeHeroCarousel
import com.nativelap.eumshoppingmall.ui.home.components.HomeNavigationRail
import com.nativelap.eumshoppingmall.ui.home.components.HomeProductCard
import com.nativelap.eumshoppingmall.ui.home.components.HomeSearchBar
import com.nativelap.eumshoppingmall.ui.home.components.HomeSectionHeader
import com.nativelap.eumshoppingmall.ui.home.components.HomeSeeAllProductsButton
import com.nativelap.eumshoppingmall.ui.home.components.HomeTopBar
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import com.nativelap.eumshoppingmall.ui.theme.eumColors

@Composable
fun HomeRoute(
    categories: List<HomeCategoryUiModel> = emptyList(),
    recommendedProducts: List<HomeProductUiModel> = emptyList(),
    todayProducts: List<HomeProductUiModel> = emptyList(),
    discountProducts: List<HomeProductUiModel> = emptyList(),
    bestSellerProducts: List<HomeProductUiModel> = emptyList(),
    productsLoading: Boolean = false,
    productsLoadFailed: Boolean = false,
    onRetryProducts: () -> Unit = {},
    cartItemCount: Int = 0,
    selectedTab: MainNavigationTab = MainNavigationTab.Home,
    onSearchFieldClick: () -> Unit = {},
    onCategoryClick: (HomeCategoryUiModel) -> Unit = {},
    onProductClick: (HomeProductUiModel) -> Unit = {},
    featuredBrands: List<DiscoveryBrand> = emptyList(),
    onBrandClick: (DiscoveryBrand) -> Unit = {},
    onHeroAction: (HomeHeroActionId) -> Unit = {},
    onServerDestinationClick: (String?) -> Unit = {},
    onMenuClick: () -> Unit = {},
    // 섹션 전체 보기와 하단 전체 상품 보기가 고른 목록 preset을 넘긴다.
    onSeeProductsClick: (ProductCollection) -> Unit,
    onFavoriteClick: (HomeProductUiModel) -> Unit = {},
    isFavoriteAllowed: Boolean = true,
    onFavoriteBlocked: () -> Unit = {},
    onNavigationSelected: (MainNavigationTab) -> Unit = {},
    onQuickAddToCart: ((HomeProductUiModel) -> Unit)? = null,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    serverBanners: List<DiscoveryBanner> = emptyList(),
    serverHeroSlides: List<DiscoveryHeroSlide> = emptyList(),
    serverPromoBanners: List<DiscoveryPromoBanner> = emptyList(),
    serverServiceBenefits: List<DiscoveryServiceBenefit> = emptyList(),
    serverNewProducts: List<HomeProductUiModel> = emptyList(),
    serverFeaturedProducts: List<HomeProductUiModel> = emptyList(),
) {
    var favoriteProductIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    // 베스트 탭 선택은 Route가 보관하고, null이면 전체 상품을 보여 준다.
    var selectedBestCategoryId by rememberSaveable { mutableStateOf<String?>(null) }
    HomeScreen(
        recommendedProducts = recommendedProducts,
        todayProducts = todayProducts,
        discountProducts = discountProducts,
        bestSellerProducts = bestSellerProducts.filterByBestCategory(selectedBestCategoryId),
        categories = categories,
        bestCategories = categories.withBestProducts(bestSellerProducts),
        productsLoading = productsLoading,
        productsLoadFailed = productsLoadFailed,
        onRetryProducts = onRetryProducts,
        showQuickCart = onQuickAddToCart != null,
        snackbarHostState = snackbarHostState,
        serverBanners = serverBanners,
        serverHeroSlides = serverHeroSlides,
        serverPromoBanners = serverPromoBanners,
        serverServiceBenefits = serverServiceBenefits,
        serverNewProducts = serverNewProducts,
        serverFeaturedProducts = serverFeaturedProducts,
        featuredBrands = featuredBrands,
        onBrandClick = onBrandClick,
        selectedBestCategoryId = selectedBestCategoryId,
        cartItemCount = cartItemCount,
        selectedNavigation = selectedTab,
        favoriteProductIds = favoriteProductIds,
        onEvent = { event ->
            when (event) {
                HomeScreenEvent.SearchFieldClicked -> onSearchFieldClick()

                is HomeScreenEvent.CategoryClicked -> onCategoryClick(event.category)

                is HomeScreenEvent.BrandClicked -> onBrandClick(event.brand)

                is HomeScreenEvent.BestCategorySelected -> selectedBestCategoryId = event.categoryId

                is HomeScreenEvent.QuickCartClicked -> onQuickAddToCart?.invoke(event.product)

                is HomeScreenEvent.ProductClicked -> onProductClick(event.product)

                is HomeScreenEvent.HeroActionClicked -> onHeroAction(event.action)

                is HomeScreenEvent.ServerDestinationClicked -> onServerDestinationClick(event.destination)

                HomeScreenEvent.MenuClicked -> onMenuClick()

                is HomeScreenEvent.SeeProductsClicked -> onSeeProductsClick(event.preset)

                is HomeScreenEvent.FavoriteClicked -> if (!isFavoriteAllowed) {
                    onFavoriteBlocked()
                } else {
                    val product = event.product
                    favoriteProductIds = if (product.id in favoriteProductIds) {
                        favoriteProductIds - product.id
                    } else {
                        favoriteProductIds + product.id
                    }
                    onFavoriteClick(product)
                }

                is HomeScreenEvent.NavigationSelected -> onNavigationSelected(event.item)
            }
        },
    )
}

@Composable
private fun HomeScreen(
    recommendedProducts: List<HomeProductUiModel>,
    todayProducts: List<HomeProductUiModel>,
    discountProducts: List<HomeProductUiModel>,
    bestSellerProducts: List<HomeProductUiModel>,
    productsLoading: Boolean,
    productsLoadFailed: Boolean,
    onRetryProducts: () -> Unit,
    categories: List<HomeCategoryUiModel>,
    bestCategories: List<HomeCategoryUiModel>,
    showQuickCart: Boolean,
    snackbarHostState: SnackbarHostState,
    serverBanners: List<DiscoveryBanner>,
    serverHeroSlides: List<DiscoveryHeroSlide>,
    serverPromoBanners: List<DiscoveryPromoBanner>,
    serverServiceBenefits: List<DiscoveryServiceBenefit>,
    serverNewProducts: List<HomeProductUiModel>,
    serverFeaturedProducts: List<HomeProductUiModel>,
    featuredBrands: List<DiscoveryBrand>,
    onBrandClick: (DiscoveryBrand) -> Unit,
    selectedBestCategoryId: String?,
    cartItemCount: Int,
    selectedNavigation: MainNavigationTab,
    favoriteProductIds: Set<String>,
    onEvent: (HomeScreenEvent) -> Unit,
) {
    // 담기 버튼은 담기 동작을 넘긴 경우에만 카드에 나온다.
    val quickCartAction: (HomeProductUiModel) -> (() -> Unit)? = { product ->
        if (showQuickCart) {
            { onEvent(HomeScreenEvent.QuickCartClicked(product)) }
        } else {
            null
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp
        Scaffold(
            contentWindowInsets = WindowInsets(0.dp),
            snackbarHost = { EumSnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isExpanded) {
                    HomeTopBar(
                        onMenuClick = { onEvent(HomeScreenEvent.MenuClicked) },
                        modifier = Modifier.statusBarsPadding(),
                    )
                }
            },
            bottomBar = {
                if (!isExpanded) {
                    HomeBottomNavigation(
                        selectedItem = selectedNavigation,
                        onItemSelected = { onEvent(HomeScreenEvent.NavigationSelected(it)) },
                        cartItemCount = cartItemCount,
                    )
                }
            },
            containerColor = MaterialTheme.eumColors.background,
        ) { contentPadding ->
            Row(Modifier.fillMaxSize().padding(contentPadding)) {
                if (isExpanded) {
                    HomeNavigationRail(
                        selectedItem = selectedNavigation,
                        onItemSelected = { onEvent(HomeScreenEvent.NavigationSelected(it)) },
                        cartItemCount = cartItemCount,
                    )
                }
                Column(Modifier.weight(1f).fillMaxSize()) {
                    if (isExpanded) {
                        HomeTopBar(
                            onMenuClick = {},
                            modifier = Modifier.statusBarsPadding(),
                            showMenu = false,
                            horizontalPadding = EumSpacing.topBarInset,
                        )
                    }
                    BoxWithConstraints(
                        Modifier.weight(1f).fillMaxWidth().then(
                            if (isExpanded) Modifier.navigationBarsPadding() else Modifier,
                        ),
                    ) {
                        val maxContentWidth = if (maxWidth >= 1080.dp) 1080.dp else 680.dp
                        val contentWidth = maxWidth.coerceAtMost(maxContentWidth)
                        val columnCount = ((contentWidth - EumSpacing.x40 + EumSpacing.x12) / 181.dp)
                            .toInt().coerceIn(2, 4)
                        // 베스트 순위는 탭으로 거른 뒤 보이는 순서대로 매긴다.
                        val productRows = bestSellerProducts.withSectionRanks().chunked(columnCount)
                        val bottomListPadding = if (LocalDensity.current.fontScale >= 1.5f) 96.dp else EumSpacing.x24
                        LazyColumn(
                            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                                .widthIn(max = maxContentWidth).fillMaxHeight(),
                            contentPadding = PaddingValues(top = EumSpacing.x8, bottom = bottomListPadding),
                            verticalArrangement = Arrangement.spacedBy(0.dp),
                        ) {
                            item {
                                // 홈 검색바는 입력을 받지 않는다. 탭하면 SearchFieldClicked만 보내고, 검색 탭으로 간다(공유 검색어는 읽지 않는다).
                                HomeSearchBar(
                                    onSearchClick = { onEvent(HomeScreenEvent.SearchFieldClicked) },
                                    modifier = Modifier.padding(horizontal = EumSpacing.x20),
                                )
                            }
                            item { Spacer(Modifier.height(EumSpacing.x16)) }
                            if (serverHeroSlides.isNotEmpty()) {
                                item(key = "server-hero-slides") {
                                    androidx.compose.foundation.lazy.LazyRow(
                                        contentPadding = PaddingValues(horizontal = EumSpacing.x20),
                                        horizontalArrangement = Arrangement.spacedBy(EumSpacing.x12),
                                    ) {
                                        items(serverHeroSlides.size) { index ->
                                            val slide = serverHeroSlides[index]
                                            Column(Modifier.widthIn(min = 280.dp, max = 340.dp)) {
                                                com.nativelap.eumshoppingmall.ui.theme.EumRemoteImage(slide.imageUrl, slide.title, Modifier.fillMaxWidth().height(EumSpacing.x160))
                                                slide.eyebrow?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
                                                slide.title?.let { Text(it, style = MaterialTheme.typography.titleLarge) }
                                                slide.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                                slide.ctaLabel?.let { label ->
                                                    androidx.compose.material3.TextButton(onClick = { onEvent(HomeScreenEvent.ServerDestinationClicked(slide.destination)) }) { Text(label) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(EumSpacing.x24)) }
                            if (productsLoading) {
                                item(key = "api-products-loading") {
                                    Column(
                                        Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }
                            if (productsLoadFailed) {
                                item(key = "api-products-error") {
                                    Column(
                                        Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x20),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text("상품을 불러오지 못했습니다.", style = MaterialTheme.typography.bodyMedium)
                                        TextButton(onClick = onRetryProducts) { Text("다시 시도") }
                                    }
                                }
                            }
                            if (serverBanners.isNotEmpty()) {
                                item(key = "server-home-banners") {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x20),
                                        verticalArrangement = Arrangement.spacedBy(EumSpacing.x12),
                                    ) {
                                        serverBanners.forEach { banner ->
                                            androidx.compose.foundation.layout.Column(
                                                verticalArrangement = Arrangement.spacedBy(EumSpacing.x8),
                                            ) {
                                                com.nativelap.eumshoppingmall.ui.theme.EumRemoteImage(
                                                    banner.imageUrl,
                                                    banner.title,
                                                    Modifier.fillMaxWidth().height(EumSpacing.x160),
                                                )
                                                banner.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
                                                banner.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                            }
                                        }
                                    }
                                }
                            }
                            if (serverPromoBanners.isNotEmpty()) {
                                item(key = "server-promo-banners") {
                                    Column(Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x20), verticalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
                                        serverPromoBanners.forEach { banner ->
                                            val destination = banner.destination
                                            Column(Modifier.fillMaxWidth().then(if (destination != null) Modifier.clickable { onEvent(HomeScreenEvent.ServerDestinationClicked(destination)) } else Modifier)) {
                                                com.nativelap.eumshoppingmall.ui.theme.EumRemoteImage(banner.imageUrl, banner.title.joinToString(" "), Modifier.fillMaxWidth().height(EumSpacing.x100 + EumSpacing.x20))
                                                Text(banner.title.joinToString(" "), style = MaterialTheme.typography.titleMedium)
                                                banner.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                                            }
                                        }
                                    }
                                }
                            }
                            if (serverServiceBenefits.isNotEmpty()) {
                                item(key = "server-service-benefits") {
                                    Column(Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x20), verticalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
                                        serverServiceBenefits.forEach { benefit ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
                                                com.nativelap.eumshoppingmall.ui.theme.EumRemoteImage(benefit.imageUrl, benefit.title, Modifier.size(EumSpacing.x52))
                                                Column {
                                                    benefit.title?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                                                    benefit.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (categories.isNotEmpty()) {
                                item(key = "home-categories") {
                                    HomeCategoryRow(
                                        categories = categories,
                                        onCategoryClick = { onEvent(HomeScreenEvent.CategoryClicked(it)) },
                                    )
                                }
                                item { Spacer(Modifier.height(EumSpacing.x24)) }
                            }
                            if (featuredBrands.isNotEmpty()) {
                                item(key = "home-featured-brands") {
                                    Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
                                        Text(
                                            stringResource(R.string.home_featured_brands),
                                            Modifier.padding(horizontal = EumSpacing.x20),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.eumColors.textPrimary,
                                        )
                                        LazyRow(
                                            contentPadding = PaddingValues(horizontal = EumSpacing.x20),
                                            horizontalArrangement = Arrangement.spacedBy(EumSpacing.x12),
                                        ) {
                                            items(featuredBrands, key = { it.id }) { brand ->
                                                Column(
                                                    Modifier.widthIn(min = 112.dp).clickable {
                                                        onEvent(HomeScreenEvent.BrandClicked(brand))
                                                    }.padding(EumSpacing.x8),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(EumSpacing.x8),
                                                ) {
                                                    com.nativelap.eumshoppingmall.ui.theme.EumRemoteImage(
                                                        brand.logoUrl,
                                                        brand.name,
                                                        Modifier.size(EumSpacing.x64),
                                                    )
                                                    Text(brand.name, style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                                item { Spacer(Modifier.height(EumSpacing.x24)) }
                            }
                            item(key = "home-recommended-products") {
                                HomeProductSection(
                                    title = stringResource(R.string.home_recommended_products),
                                    products = recommendedProducts,
                                    quickCartAction = quickCartAction,
                                    favoriteProductIds = favoriteProductIds,
                                    onProductClick = { onEvent(HomeScreenEvent.ProductClicked(it)) },
                                    onFavoriteClick = { onEvent(HomeScreenEvent.FavoriteClicked(it)) },
                                    onSeeAllClick = { onEvent(HomeScreenEvent.SeeProductsClicked(ProductCollection.Recommended)) },
                                )
                            }
                            if (serverNewProducts.isNotEmpty()) {
                                item(key = "server-new-products") {
                                    HomeProductSection(
                                        title = "신상품",
                                        products = serverNewProducts,
                                        quickCartAction = quickCartAction,
                                        favoriteProductIds = favoriteProductIds,
                                        onProductClick = { onEvent(HomeScreenEvent.ProductClicked(it)) },
                                        onFavoriteClick = { onEvent(HomeScreenEvent.FavoriteClicked(it)) },
                                        onSeeAllClick = { onEvent(HomeScreenEvent.SeeProductsClicked(ProductCollection.All)) },
                                    )
                                }
                            }
                            if (serverFeaturedProducts.isNotEmpty()) {
                                item(key = "server-featured-products") {
                                    HomeProductSection(
                                        title = "대표 상품",
                                        products = serverFeaturedProducts,
                                        quickCartAction = quickCartAction,
                                        favoriteProductIds = favoriteProductIds,
                                        onProductClick = { onEvent(HomeScreenEvent.ProductClicked(it)) },
                                        onFavoriteClick = { onEvent(HomeScreenEvent.FavoriteClicked(it)) },
                                        onSeeAllClick = { onEvent(HomeScreenEvent.SeeProductsClicked(ProductCollection.Featured)) },
                                    )
                                }
                            }
                            item { Spacer(Modifier.height(EumSpacing.x40)) }
                            if (todayProducts.isNotEmpty()) {
                                item(key = "home-today-products") {
                                    HomeProductSection(
                                        title = stringResource(R.string.home_today_products),
                                        products = todayProducts,
                                        quickCartAction = quickCartAction,
                                        favoriteProductIds = favoriteProductIds,
                                        onProductClick = { onEvent(HomeScreenEvent.ProductClicked(it)) },
                                        onFavoriteClick = { onEvent(HomeScreenEvent.FavoriteClicked(it)) },
                                        onSeeAllClick = { onEvent(HomeScreenEvent.SeeProductsClicked(ProductCollection.Today)) },
                                    )
                                }
                                item { Spacer(Modifier.height(EumSpacing.x40)) }
                            }
                            item {
                                HomeSectionHeader(
                                    title = stringResource(R.string.home_best_sellers),
                                    modifier = Modifier.padding(horizontal = EumSpacing.x20),
                                    onSeeAllClick = { onEvent(HomeScreenEvent.SeeProductsClicked(ProductCollection.Featured)) },
                                )
                            }
                            item(key = "home-best-category-tabs") {
                                HomeBestCategoryTabs(
                                    categories = bestCategories,
                                    selectedCategoryId = selectedBestCategoryId,
                                    onCategorySelected = { onEvent(HomeScreenEvent.BestCategorySelected(it)) },
                                )
                            }
                            item { Spacer(Modifier.height(EumSpacing.x16)) }
                            if (bestSellerProducts.isEmpty()) {
                                item { HomeEmptyProductMessage() }
                            } else {
                                items(productRows.size, key = { index -> productRows[index].joinToString { it.id } }) { rowIndex ->
                                    val rowProducts = productRows[rowIndex]
                                    val gap = EumSpacing.x12
                                    val itemWidth = (contentWidth - EumSpacing.x40 - gap * (columnCount - 1)) / columnCount
                                    // 같은 행의 카드는 가장 높은 카드에 맞춘다.
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x20).height(IntrinsicSize.Max),
                                        horizontalArrangement = Arrangement.spacedBy(gap),
                                    ) {
                                        rowProducts.forEach { product ->
                                            HomeProductCard(
                                                product = product,
                                                isFavorite = product.id in favoriteProductIds,
                                                onClick = { onEvent(HomeScreenEvent.ProductClicked(it)) },
                                                onFavoriteClick = { onEvent(HomeScreenEvent.FavoriteClicked(it)) },
                                                modifier = Modifier.width(itemWidth).fillMaxHeight(),
                                                onQuickCartClick = quickCartAction(product),
                                            )
                                        }
                                        repeat(columnCount - rowProducts.size) { Spacer(Modifier.width(itemWidth)) }
                                    }
                                    if (rowIndex < productRows.lastIndex) {
                                        Spacer(Modifier.height(EumSpacing.x24))
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(EumSpacing.x16)) }
                            item {
                                HomeSeeAllProductsButton(
                                    { onEvent(HomeScreenEvent.SeeProductsClicked(ProductCollection.All)) },
                                    Modifier.padding(horizontal = EumSpacing.x20),
                                )
                            }
                            item { Spacer(Modifier.height(EumSpacing.x40)) }
                            // 할인 섹션은 베스트 섹션 뒤에 두고, 상품이 없으면 숨긴다.
                            if (discountProducts.isNotEmpty()) {
                                item(key = "home-discount-products") {
                                    HomeProductSection(
                                        title = stringResource(R.string.home_discount_products),
                                        products = discountProducts,
                                        quickCartAction = quickCartAction,
                                        favoriteProductIds = favoriteProductIds,
                                        onProductClick = { onEvent(HomeScreenEvent.ProductClicked(it)) },
                                        onFavoriteClick = { onEvent(HomeScreenEvent.FavoriteClicked(it)) },
                                        onSeeAllClick = { onEvent(HomeScreenEvent.SeeProductsClicked(ProductCollection.Discounted)) },
                                    )
                                }
                                item { Spacer(Modifier.height(EumSpacing.x40)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeProductSection(
    title: String,
    products: List<HomeProductUiModel>,
    favoriteProductIds: Set<String>,
    onProductClick: (HomeProductUiModel) -> Unit,
    onFavoriteClick: (HomeProductUiModel) -> Unit,
    onSeeAllClick: () -> Unit,
    quickCartAction: (HomeProductUiModel) -> (() -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x16)) {
        HomeSectionHeader(
            title = title,
            modifier = Modifier.padding(horizontal = EumSpacing.x20),
            onSeeAllClick = onSeeAllClick,
        )
        if (products.isEmpty()) {
            HomeEmptyProductMessage()
        } else {
            androidx.compose.foundation.lazy.LazyRow(
                contentPadding = PaddingValues(horizontal = EumSpacing.x20),
                horizontalArrangement = Arrangement.spacedBy(EumSpacing.x12),
            ) {
                items(products.size, key = { products[it].id }) { index ->
                    HomeProductCard(
                        product = products[index],
                        isFavorite = products[index].id in favoriteProductIds,
                        onClick = onProductClick,
                        onFavoriteClick = onFavoriteClick,
                        modifier = Modifier.width(148.dp).heightIn(min = 248.dp),
                        onQuickCartClick = quickCartAction(products[index]),
                    )
                }
            }
        }
    }
}

// 베스트 셀러 카테고리 탭. 선택 상태는 Route가 가지며, 여기서는 이벤트만 올린다.
@Composable
private fun HomeBestCategoryTabs(
    categories: List<HomeCategoryUiModel>,
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = EumSpacing.pageGutter),
        horizontalArrangement = Arrangement.spacedBy(EumSpacing.x8),
    ) {
        item(key = "best-tab-all") {
            FilterChip(
                label = { Text(stringResource(R.string.home_best_category_all)) },
                selected = selectedCategoryId == null,
                onClick = { onCategorySelected(null) },
            )
        }
        items(categories, key = { category -> category.id }) { category ->
            FilterChip(
                label = { Text(category.name ?: category.labelResId?.let { stringResource(it) }.orEmpty()) },
                selected = category.id == selectedCategoryId,
                onClick = { onCategorySelected(category.id) },
            )
        }
    }
}

@Composable
private fun HomeEmptyProductMessage() {
    Text(
        text = stringResource(R.string.home_products_empty),
        modifier = Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x20, vertical = EumSpacing.x16),
        color = MaterialTheme.eumColors.textTertiary,
    )
}
