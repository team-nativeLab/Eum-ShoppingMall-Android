package com.nativelap.eumshoppingmall.navigation

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.ui.NavDisplay
import com.nativelap.eumshoppingmall.BuildConfig
import com.nativelap.eumshoppingmall.R
import com.nativelap.eumshoppingmall.core.model.catalog.ProductQuery
import com.nativelap.eumshoppingmall.core.model.catalog.ProductSummary
import com.nativelap.eumshoppingmall.data.local.CartLine
import com.nativelap.eumshoppingmall.data.local.CartLineReplaceResult
import com.nativelap.eumshoppingmall.feature.account.view.AccountRoute
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountPage
import com.nativelap.eumshoppingmall.feature.auth.AuthLoginScreen
import com.nativelap.eumshoppingmall.feature.catalog.CatalogDetailFeatureRoute
import com.nativelap.eumshoppingmall.feature.catalog.CatalogDetailState
import com.nativelap.eumshoppingmall.feature.catalog.CatalogFeatureViewModel
import com.nativelap.eumshoppingmall.feature.catalog.CatalogProductsViewModel
import com.nativelap.eumshoppingmall.feature.catalog.CatalogSkuSelection
import com.nativelap.eumshoppingmall.feature.support.view.MemberInquiryPendingScreen
import com.nativelap.eumshoppingmall.feature.support.view.PublicContentRoute
import com.nativelap.eumshoppingmall.feature.support.view.SupportApiHomeRoute
import com.nativelap.eumshoppingmall.ui.account.view.AccountDrawerRoute
import com.nativelap.eumshoppingmall.ui.account.view.AccountHomeNavigationAdapter
import com.nativelap.eumshoppingmall.ui.auth.SocialCredentialProvider
import com.nativelap.eumshoppingmall.ui.auth.findActivity
import com.nativelap.eumshoppingmall.ui.benefits.CouponRoute
import com.nativelap.eumshoppingmall.ui.benefits.PointsRoute
import com.nativelap.eumshoppingmall.ui.cart.view.CartRoute
import com.nativelap.eumshoppingmall.ui.catalog.CartAddOutcome
import com.nativelap.eumshoppingmall.ui.catalog.CartEditOutcome
import com.nativelap.eumshoppingmall.ui.catalog.CatalogCategoryDefinitions
import com.nativelap.eumshoppingmall.ui.catalog.CatalogCategoryRoute
import com.nativelap.eumshoppingmall.ui.catalog.CatalogPriceUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogProductDetailRoute
import com.nativelap.eumshoppingmall.ui.catalog.CatalogProductListRoute
import com.nativelap.eumshoppingmall.ui.catalog.CatalogProductUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogSearchResultsRoute
import com.nativelap.eumshoppingmall.ui.catalog.CatalogSearchRoute
import com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset
import com.nativelap.eumshoppingmall.ui.catalog.QuickCartGate
import com.nativelap.eumshoppingmall.ui.catalog.SafetyCertificationType
import com.nativelap.eumshoppingmall.ui.catalog.clearedIfShown
import com.nativelap.eumshoppingmall.ui.catalog.formatWonLabel
import com.nativelap.eumshoppingmall.ui.catalog.rememberCartAddSnackbarHostState
import com.nativelap.eumshoppingmall.ui.catalog.resolveHomeQuickCartLine
import com.nativelap.eumshoppingmall.ui.catalog.resolveQuickCartLine
import com.nativelap.eumshoppingmall.ui.catalog.saveAddToCartLines
import com.nativelap.eumshoppingmall.ui.catalog.toCartLines
import com.nativelap.eumshoppingmall.ui.checkout.view.CheckoutAddressRoute
import com.nativelap.eumshoppingmall.ui.checkout.view.CheckoutPaymentRoute
import com.nativelap.eumshoppingmall.ui.checkout.view.checkoutPaymentCanComplete
import com.nativelap.eumshoppingmall.ui.checkout.viewmodel.CheckoutOrderSnapshot
import com.nativelap.eumshoppingmall.ui.checkout.viewmodel.CheckoutOrderSource
import com.nativelap.eumshoppingmall.ui.checkout.viewmodel.CheckoutUiModel
import com.nativelap.eumshoppingmall.ui.checkout.viewmodel.checkoutOrderSnapshot
import com.nativelap.eumshoppingmall.ui.checkout.viewmodel.checkoutOrderSnapshotFromCartItems
import com.nativelap.eumshoppingmall.ui.checkout.viewmodel.resolveCheckoutOrderForSelection
import com.nativelap.eumshoppingmall.ui.common.DismissSnackbarOnNavigationChange
import com.nativelap.eumshoppingmall.ui.common.EumBottomBarMetrics
import com.nativelap.eumshoppingmall.ui.common.EumSnackbarHost
import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import com.nativelap.eumshoppingmall.ui.common.clearFocusOnTap
import com.nativelap.eumshoppingmall.ui.common.rememberFavoriteToggles
import com.nativelap.eumshoppingmall.ui.favorites.FavoritesRoute
import com.nativelap.eumshoppingmall.ui.home.HomeProductUiModel
import com.nativelap.eumshoppingmall.ui.home.HomeRoute
import com.nativelap.eumshoppingmall.ui.ordercomplete.view.OrderCompleteRoute
import com.nativelap.eumshoppingmall.ui.orders.view.OrderHistoryRoute
import com.nativelap.eumshoppingmall.ui.orders.viewmodel.OrderRequestType
import com.nativelap.eumshoppingmall.ui.recent.RecentProductsRoute
import com.nativelap.eumshoppingmall.ui.screendata.ShoppingScreenDataProvider
import com.nativelap.eumshoppingmall.ui.splash.SplashOverlay
import com.nativelap.eumshoppingmall.ui.support.CustomerSupportRoute
import com.nativelap.eumshoppingmall.ui.support.InquiryHistoryRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import com.nativelap.eumshoppingmall.feature.catalog.CatalogRoute as ApiCatalogRoute
import com.nativelap.eumshoppingmall.feature.events.EventsRoute as ApiEventsRoute
import com.nativelap.eumshoppingmall.feature.home.HomeRoute as ApiHomeRoute

private val ClaimSubmissionDescriptionsSaver = listSaver<Map<String, String>, String>(
    save = { descriptions -> descriptions.entries.flatMap { entry -> listOf(entry.key, entry.value) } },
    restore = { values -> values.chunked(2).filter { pair -> pair.size == 2 }.associate { pair -> pair[0] to pair[1] } },
)

@Composable
internal fun rememberClaimSubmissionDescriptions(): MutableState<Map<String, String>> = rememberSaveable(stateSaver = ClaimSubmissionDescriptionsSaver) { mutableStateOf(emptyMap()) }

/**
 * 앱의 단일 NavDisplay. 하단 탭 5개가 각자 back stack을 갖고, 드로어는 Dialog scene으로 띄운다.
 *
 * 스킬 기본 구조(로그인 전 Auth NavDisplay / 로그인 후 Main NavDisplay 분리) 대신 단일 NavDisplay를 쓴다.
 * 이 앱은 비로그인 상태에서도 홈·검색·장바구니를 쓰고 로그인은 보호된 화면 앞에서만 요구하므로, 로그인(A-13)을
 * 현재 탭 위에 [EumDestination.Login]으로 push하고 성공 시 원래 목적지로 돌아오는 구조(F4)가 IA와 맞다.
 *
 * 옵션 시트(A-05s)·배송 요청 메뉴 등 화면 안 시트·다이얼로그는 아직 각 Route의 내부 상태로 연다(후속 작업에서 overlay로 이전).
 */
@Composable
fun EumMainNavDisplay(
    cartItemCount: Int,
    /** 저장된 장바구니 줄. null이면 아직 읽지 못한 상태라 편집 원본을 판정하지 않는다. */
    savedCartLines: List<CartLine>?,
    screenDataProvider: ShoppingScreenDataProvider,
    onAddToCart: suspend (addedLines: List<CartLine>) -> Unit,
    onCartQuantityChanged: suspend (lineId: String, quantity: Int) -> Unit,
    onCartItemsRemoved: suspend (lineIds: Set<String>) -> Unit,
    onCartLinesRestored: suspend (lines: List<CartLine>) -> Unit,
    onReplaceCartLine: suspend (sourceLineId: String, replacement: CartLine) -> CartLineReplaceResult,
    modifier: Modifier = Modifier,
) {
    val navigationState = rememberEumMainNavigationState()
    val navigator = remember(navigationState) { EumMainNavigator(navigationState) }
    val loginSession = rememberEumLoginSession()
    val restoreSession = remember { org.koin.mp.KoinPlatform.getKoin().get<com.nativelap.eumshoppingmall.core.domain.auth.RestoreSessionUseCase>() }
    var sessionRestoreCompleted by remember { mutableStateOf(false) }
    var previousLoginState by remember { mutableStateOf(false) }
    LaunchedEffect(restoreSession, navigator, loginSession) {
        val restored = runCatching { restoreSession() }.getOrDefault(false)
        loginSession.restoreSession(restored)
        if (!restored) navigator.clearSessionAndOpenHome()
        sessionRestoreCompleted = true
    }
    val tokenStore = remember { org.koin.mp.KoinPlatform.getKoin().get<com.nativelap.eumshoppingmall.core.session.SecureTokenStore>() }
    LaunchedEffect(tokenStore) {
        tokenStore.sessionState.collect { active ->
            if (sessionRestoreCompleted) loginSession.updateSessionState(active)
        }
    }
    val sessionExpiredEvents = remember { org.koin.mp.KoinPlatform.getKoin().get<com.nativelap.eumshoppingmall.core.session.SessionExpiredEventBus>() }
    LaunchedEffect(sessionExpiredEvents, navigator, loginSession) {
        sessionExpiredEvents.events.collect {
            if (shouldResetAfterSessionEnd(tokenStore.accessTokenSnapshot())) {
                loginSession.markLoggedOut()
                navigator.clearSessionAndOpenHome()
                sessionRestoreCompleted = true
            }
        }
    }
    val socialCredentials = remember { SocialCredentialProvider(BuildConfig.GOOGLE_SERVER_CLIENT_ID, BuildConfig.KAKAO_NATIVE_APP_KEY) }
    val appAuthRepository = remember { org.koin.mp.KoinPlatform.getKoin().get<com.nativelap.eumshoppingmall.core.domain.AppAuthRepository>() }
    val context = LocalContext.current
    val addressSelection = rememberEumAddressSelection()
    val snackbarHostState = remember { SnackbarHostState() }
    val signupWelcomeMessage = stringResource(R.string.flow_signup_welcome)
    val marketingConsentWithdrawnMessage = stringResource(R.string.settings_marketing_updated)
    val marketingConsentWithdrawFailedMessage = stringResource(R.string.settings_marketing_update_failed)
    val unavailableActionMessage = stringResource(R.string.flow_feature_unavailable)
    val logoutFailureMessage = stringResource(R.string.account_logout_failure)
    val claimMockSubmissionDescriptionFormat = stringResource(R.string.request_mock_submission_format)
    val claimSubmissionDescriptions = rememberClaimSubmissionDescriptions()
    val saveClaimSubmissionDescription: (String, String) -> Unit = { orderId, description ->
        claimSubmissionDescriptions.value = claimSubmissionDescriptions.value + (orderId to description)
    }
    val signedInFallbackName = stringResource(R.string.account_member_fallback)
    val checkoutUnavailableLabel = stringResource(R.string.checkout_order_information_unavailable)
    // 결제 직후 장바구니 제거는 결제 화면이 사라져도 끝나야 하므로 화면 밖 scope에서 실행한다.
    val orderScope = rememberCoroutineScope()
    val showUnavailableAction: () -> Unit = remember(snackbarHostState, orderScope, unavailableActionMessage) {
        {
            orderScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    message = unavailableActionMessage,
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }
    val showLogoutFailure: () -> Unit = remember(snackbarHostState, orderScope, logoutFailureMessage) {
        {
            orderScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message = logoutFailureMessage, duration = SnackbarDuration.Long)
            }
        }
    }
    val entryContext = remember(navigator, loginSession, screenDataProvider, showUnavailableAction, claimSubmissionDescriptions.value, saveClaimSubmissionDescription, claimMockSubmissionDescriptionFormat, orderScope, appAuthRepository, marketingConsentWithdrawnMessage, marketingConsentWithdrawFailedMessage) {
        EumEntryContext(
            navigator,
            loginSession,
            screenDataProvider,
            showUnavailableAction,
            claimSubmissionDescriptions.value,
            saveClaimSubmissionDescription,
            claimMockSubmissionDescriptionFormat,
            onLogout = {
                // coordinator는 첫 네트워크 suspend 전에 보안 저장소를 비운다.
                org.koin.mp.KoinPlatform.getKoin()
                    .get<kotlinx.coroutines.CoroutineScope>(org.koin.core.qualifier.named(com.nativelap.eumshoppingmall.PROCESS_SCOPE))
                    .launch(start = CoroutineStart.UNDISPATCHED) {
                        runCatching { org.koin.mp.KoinPlatform.getKoin().get<com.nativelap.eumshoppingmall.core.domain.auth.AuthRepository>().logout() }
                    }
                loginSession.markLoggedOut()
                navigator.clearSessionAndOpenHome()
            },
            onMarketingConsentWithdraw = { succeeded ->
                orderScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(
                        message = if (succeeded) marketingConsentWithdrawnMessage else marketingConsentWithdrawFailedMessage,
                        duration = SnackbarDuration.Short,
                    )
                }
            },
        )
    }
    val favoriteToggles = rememberFavoriteToggles(
        initialFavoriteIds = emptySet(),
        isLoggedIn = loginSession.isLoggedIn,
        onLoginRequired = entryContext::openLogin,
    )
    LaunchedEffect(loginSession.isLoggedIn) {
        if (previousLoginState && !loginSession.isLoggedIn) {
            favoriteToggles.clear()
            navigator.resetAfterLogout()
        }
        previousLoginState = loginSession.isLoggedIn
    }
    DismissSnackbarOnNavigationChange(snackbarHostState, navigationState.currentBackStack.lastOrNull())
    val currentOnCartItemsRemoved by rememberUpdatedState(onCartItemsRemoved)
    val currentCartItemCount by rememberUpdatedState(cartItemCount)
    val currentSavedCartLines by rememberUpdatedState(savedCartLines)
    // 담기 결과는 Route가 아니라 여기서 보관한다. Route가 사라져도 결과가 남아 다음 화면 구성에서 안내된다.
    var cartAddOutcome by rememberSaveable(stateSaver = CartAddOutcome.Saver) { mutableStateOf<CartAddOutcome?>(null) }
    // 편집 화면이 장바구니로 넘기는 안내 결과. 장바구니 화면이 한 번 보여 주면 표시를 남기고 비운다(C).
    var cartEditOutcome by rememberSaveable(stateSaver = CartEditOutcome.Saver) { mutableStateOf<CartEditOutcome?>(null) }
    var activeCheckoutOrder by rememberSaveable(stateSaver = CheckoutOrderSnapshot.Saver) { mutableStateOf<CheckoutOrderSnapshot?>(null) }
    LaunchedEffect(navigationState.currentBackStack.lastOrNull(), activeCheckoutOrder) {
        val destination = navigationState.currentBackStack.lastOrNull()
        if ((destination is EumDestination.CheckoutAddress || destination is EumDestination.CheckoutPayment) && activeCheckoutOrder == null) {
            showUnavailableAction()
        }
    }
    val currentCartAddOutcome by rememberUpdatedState(cartAddOutcome)
    // 카드 담기는 상세의 옵션 없는 담기와 같은 줄 형식을 쓴다. 결과는 상세와 같은 cartAddOutcome에 남겨 Route가 안내한다.
    val defaultOptionLabel = stringResource(R.string.catalog_option_default_label)
    // 담기가 끝나기 전의 연타는 한 번만 처리한다(상세의 닫기 게이트와 같은 방식).
    val quickCartGate = remember { QuickCartGate() }
    // 담기 한 줄을 저장하고 결과를 cartAddOutcome에 남긴다. 연타는 게이트에서 한 번만 받는다.
    val addQuickCartLine: (CartLine) -> Unit = { line ->
        if (quickCartGate.tryEnter()) {
            orderScope.launch {
                try {
                    val saved = saveAddToCartLines(1) { onAddToCart(listOf(line)) }
                    cartAddOutcome = CartAddOutcome(serial = System.nanoTime(), saved = saved)
                } finally {
                    quickCartGate.exit()
                }
            }
        }
    }
    val quickAddToCart: (CatalogProductUiModel) -> Unit = { product ->
        resolveQuickCartLine(product, defaultOptionLabel)?.let(addQuickCartLine)
    }
    val quickAddHomeProduct: (HomeProductUiModel) -> Unit = { product ->
        resolveHomeQuickCartLine(product, defaultOptionLabel)?.let(addQuickCartLine)
    }
    val discoveryFavoriteToggles = rememberFavoriteToggles(
        initialFavoriteIds = emptySet(),
        isLoggedIn = loginSession.isLoggedIn,
        onLoginRequired = entryContext::openLogin,
    )
    val quickAddDiscoveryProduct: (com.nativelap.eumshoppingmall.core.model.DiscoveryProduct) -> Unit = { product ->
        if (!loginSession.isLoggedIn) {
            entryContext.openLogin()
        } else {
            val catalogProduct = CatalogProductUiModel(
                id = product.id.toString(),
                name = product.name,
                price = when {
                    product.priceVisible == false -> com.nativelap.eumshoppingmall.ui.catalog.CatalogPriceUiModel.Undisclosed

                    product.price != null -> product.price?.let { currentPrice ->
                        com.nativelap.eumshoppingmall.ui.catalog.CatalogPriceUiModel.Available(
                            currentLabel = formatWonLabel(currentPrice),
                            originalLabel = product.listPrice?.let(::formatWonLabel),
                            unitPriceWon = currentPrice,
                        )
                    } ?: com.nativelap.eumshoppingmall.ui.catalog.CatalogPriceUiModel.Unknown

                    else -> com.nativelap.eumshoppingmall.ui.catalog.CatalogPriceUiModel.Unknown
                },
                imageUrl = product.imageUrl,
                isSoldOut = product.soldOut == true || product.status == "SOLD_OUT",
                hasOptions = product.optionRequired,
            )
            quickAddToCart(catalogProduct)
        }
    }

    // 맨 위가 인증 화면일 때만 세션을 갱신하고 이동한다. 늦게 도착한 성공 콜백이 세션만 바꾸는 불일치를 막는다.
    fun completeAuthentication(): Boolean {
        val topKey = navigationState.currentBackStack.lastOrNull() ?: return false
        if (!isAuthDestination(topKey)) return false
        // 세션을 먼저 갱신한 뒤 이동해, 도착한 화면이 로그인 상태로 그려지게 한다.
        loginSession.markLoggedIn()
        navigator.completeLogin()
        return true
    }

    // 카테고리 탭과 홈 카테고리 행의 단일 이동 경로. 상품이 없는 카테고리는 목록 목적지를 만들지 않아 이동하지 않는다.
    fun openCategory(categoryId: String?) {
        destinationForCategoryIfAvailable(categoryId, screenDataProvider.productList(categoryId))
            ?.let { destination -> navigator.push(destination) }
    }
    val entryProvider = remember(
        navigationState,
        navigator,
        screenDataProvider,
        addressSelection,
        entryContext,
        loginSession,
        onAddToCart,
        showUnavailableAction,
        signedInFallbackName,
        quickAddHomeProduct,
    ) {
        entryProvider<NavKey> {
            entry<EumDestination.Home> {
                ApiHomeRoute(
                    onCategoryClick = { category -> navigator.push(EumDestination.ProductList(categoryId = category.id.toString())) },
                    onProductClick = { product -> navigator.push(EumDestination.ProductDetail(product.id.toString())) },
                    onSearchClick = { navigator.closeTopAndOpenTabRoot(MainNavigationTab.Search) },
                    onBrandClick = { brand -> navigator.push(EumDestination.BrandDetail(brand.id.toString())) },
                    onSeeProductsClick = { collection ->
                        val preset = when (collection) {
                            "featured" -> com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset.Best
                            "today" -> com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset.Today
                            "discounted" -> com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset.Discount
                            else -> com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset.All
                        }
                        navigator.push(EumDestination.ProductList(preset = preset))
                    },
                    onEventsClick = { navigator.push(EumDestination.EventList) },
                    onMenuClick = { navigator.push(EumDestination.Drawer) },
                    onNavigationSelected = navigator::navigateToTab,
                    onQuickAddToCart = quickAddHomeProduct,
                    isFavoriteAllowed = loginSession.isLoggedIn,
                    onFavoriteBlocked = entryContext::openLogin,
                    snackbarHostState = rememberCartAddSnackbarHostState(
                        cartAddOutcome = currentCartAddOutcome,
                        onCartAddOutcomeChange = { outcome -> cartAddOutcome = outcome },
                        onCartClick = { navigator.closeTopAndOpenTabRoot(MainNavigationTab.Cart) },
                    ),
                )
            }
            entry<EumDestination.Categories> {
                ApiCatalogRoute(
                    onCategoryClick = { category -> navigator.push(EumDestination.ProductList(categoryId = category.id.toString())) },
                    onBrandClick = { brand -> navigator.push(EumDestination.BrandDetail(brand.id.toString())) },
                    onProductClick = { product -> navigator.push(EumDestination.ProductDetail(product.id.toString())) },
                    onSearchClick = { navigator.navigateToTab(MainNavigationTab.Search) },
                    onMenuClick = { navigator.push(EumDestination.Drawer) },
                    onViewAllClick = { navigator.push(EumDestination.ProductList()) },
                    onTabSelected = navigator::navigateToTab,
                )
            }
            entry<EumDestination.Search> {
                ApiCatalogRoute(
                    mode = com.nativelap.eumshoppingmall.feature.catalog.CatalogEntryMode.Search,
                    onCategoryClick = { category -> navigator.push(EumDestination.ProductList(categoryId = category.id.toString())) },
                    onBrandClick = { brand -> navigator.push(EumDestination.BrandDetail(brand.id.toString())) },
                    onProductClick = { product -> navigator.push(EumDestination.ProductDetail(product.id.toString())) },
                    onQuickAddToCart = quickAddDiscoveryProduct,
                    isFavorite = discoveryFavoriteToggles::isFavorite,
                    onFavoriteToggled = discoveryFavoriteToggles::toggle,
                    onQuickAddRejected = entryContext::openLogin,
                    onPopularSearchClick = { navigator.closeTopAndOpenTabRoot(MainNavigationTab.Search) },
                    onInquiryClick = { entryContext.open(EumDestination.InquiryWrite()) },
                    onSearchSubmit = { query -> navigator.push(EumDestination.SearchResults(query)) },
                    onTabSelected = navigator::navigateToTab,
                    onMenuClick = { navigator.push(EumDestination.Drawer) },
                )
            }
            entry<EumDestination.Cart> {
                CartRoute(
                    // 저장된 장바구니 줄이 있으면 그것을 먼저 보여 주고, 없을 때만 provider의 기본 목록을 쓴다.
                    savedLines = currentSavedCartLines.orEmpty(),
                    editOutcome = cartEditOutcome,
                    onEditOutcomeChange = { outcome -> cartEditOutcome = outcome },
                    onEditOutcomeCleared = { serial -> cartEditOutcome = cartEditOutcome.clearedIfShown(serial) },
                    fallback = remember { screenDataProvider.cart() },
                    onQuantityChanged = onCartQuantityChanged,
                    onItemsRemoved = onCartItemsRemoved,
                    onCartLinesRestored = onCartLinesRestored,
                    isLoggedIn = loginSession.isLoggedIn,
                    cartItemCount = currentCartItemCount,
                    onTabSelected = navigator::navigateToTab,
                    onSearchClick = { navigator.navigateToTab(MainNavigationTab.Search) },
                    onMenuClick = { navigator.push(EumDestination.Drawer) },
                    onCheckoutClick = { selectedItems ->
                        val selectedIds = selectedItems.map { item -> item.id }
                        val savedLines = currentSavedCartLines
                        val snapshot = when {
                            savedLines == null -> null

                            savedLines.isEmpty() && screenDataProvider.enablesDebugCartFallback ->
                                checkoutOrderSnapshotFromCartItems(selectedItems)

                            savedLines.isNotEmpty() -> resolveCheckoutOrderForSelection(savedLines, selectedIds)

                            else -> null
                        }
                        if (snapshot == null) {
                            showUnavailableAction()
                        } else {
                            activeCheckoutOrder = snapshot
                            entryContext.open(EumDestination.CheckoutAddress(snapshot.cartLineIdsToRemove.toList()))
                        }
                    },
                    // 배너에서는 돌아갈 곳이 지금 장바구니이므로 보류 목적지 없이 로그인만 연다.
                    onLoginClick = { navigator.push(EumDestination.Login()) },
                    onPriceInquiryClick = { productName -> entryContext.open(EumDestination.InquiryWrite(productName)) },
                    // 빈 장바구니의 상품 둘러보기는 홈 탭 루트로 돌아간 뒤 전체 상품 목록을 연다(장바구니 기록은 남기지 않는다).
                    onBrowseProductsClick = {
                        navigator.closeTopAndOpenTabRoot(MainNavigationTab.Home)
                        navigator.push(EumDestination.ProductList())
                    },
                    onOptionChangeClick = { line -> navigator.push(EumDestination.ProductDetail(line.productId, line.lineId())) },
                )
            }
            entry<EumDestination.MyPage> {
                AccountHomeNavigationAdapter(
                    uiModel = remember(screenDataProvider, loginSession.isLoggedIn, signedInFallbackName) {
                        val myPageUiModel = screenDataProvider.myPage()
                        val profile = if (loginSession.isLoggedIn && myPageUiModel.profile.name.isBlank()) {
                            myPageUiModel.profile.copy(name = signedInFallbackName)
                        } else {
                            myPageUiModel.profile
                        }
                        myPageUiModel.copy(
                            isLoggedIn = loginSession.isLoggedIn,
                            profile = profile,
                        )
                    },
                    cartItemCount = currentCartItemCount,
                    onTabSelected = navigator::navigateToTab,
                    onLoginClick = { navigator.push(EumDestination.Login()) },
                    onDrawerClick = { navigator.push(EumDestination.Drawer) },
                    onShortcutClick = { shortcutId ->
                        EumMenuDestinations.myPageShortcut(shortcutId)?.let(entryContext::open)
                    },
                    onProductClick = { productId -> navigator.push(EumDestination.ProductDetail(productId)) },
                    onMenuRowClick = { rowId ->
                        val destination = EumMenuDestinations.myPageMenuRow(rowId)
                        if (destination == null) {
                            showUnavailableAction()
                        } else {
                            entryContext.open(destination)
                        }
                    },
                    onProfileClick = { entryContext.open(EumDestination.Account(AccountPage.PROFILE.name)) },
                )
            }
            entry<EumDestination.Drawer>(
                metadata = DialogSceneStrategy.dialog(
                    DialogProperties(
                        usePlatformDefaultWidth = false,
                        decorFitsSystemWindows = false,
                    ),
                ),
            ) {
                AccountDrawerRoute(
                    profile = remember(screenDataProvider, loginSession.isLoggedIn, signedInFallbackName) {
                        val accountProfile = screenDataProvider.drawerProfile()
                        if (loginSession.isLoggedIn && accountProfile.name.isBlank()) {
                            accountProfile.copy(name = signedInFallbackName)
                        } else {
                            accountProfile
                        }
                    },
                    isLoggedIn = loginSession.isLoggedIn,
                    // 드로어는 퇴장 애니메이션이 끝난 뒤에 이 콜백이 불린다. 맨 위가 Drawer일 때만 걷어 낸다.
                    onCloseClick = { navigator.popIfTop(EumDestination.Drawer) },
                    onMenuClick = { menuId ->
                        val destination = EumMenuDestinations.drawerMenu(menuId)
                        if (destination == null) {
                            navigator.popIfTop(EumDestination.Drawer)
                            showUnavailableAction()
                        } else {
                            // 로그인이 필요한 항목은 비로그인이면 보류 목적지를 담은 Login으로 바꿔 쌓는다(F4).
                            // replaceTop과 같은 효과이며, 퇴장 중 이미 닫힌 경우 아래 화면을 지우지 않도록 맨 위가 Drawer일 때만 바꾼다.
                            if (navigator.popIfTop(EumDestination.Drawer)) {
                                navigator.push(gateIfProtected(destination, loginSession.isLoggedIn))
                            }
                        }
                    },
                    onLogoutClick = {
                        if (navigator.popIfTop(EumDestination.Drawer)) {
                            navigator.push(EumDestination.AccountSettings)
                        }
                    },
                    onUnavailableAction = {
                        navigator.popIfTop(EumDestination.Drawer)
                        showUnavailableAction()
                    },
                )
            }
            entry<EumDestination.ProductList> { destination ->
                ApiCatalogRoute(
                    initialCategoryId = destination.categoryId?.toLongOrNull(),
                    initialCollection = when (destination.preset) {
                        com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset.Best -> "featured"
                        com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset.Today -> "today"
                        com.nativelap.eumshoppingmall.ui.catalog.ProductListPreset.Discount -> "discounted"
                        else -> null
                    },
                    onCategoryClick = { category -> navigator.push(EumDestination.ProductList(categoryId = category.id.toString())) },
                    onBrandClick = { brand -> navigator.push(EumDestination.BrandDetail(brand.id.toString())) },
                    onProductClick = { product -> navigator.push(EumDestination.ProductDetail(product.id.toString())) },
                    onQuickAddToCart = quickAddDiscoveryProduct,
                    isFavorite = discoveryFavoriteToggles::isFavorite,
                    onFavoriteToggled = discoveryFavoriteToggles::toggle,
                    onQuickAddRejected = entryContext::openLogin,
                    onBackClick = { navigator.goBack() },
                    onSearchClick = { navigator.navigateToTab(MainNavigationTab.Search) },
                    onTabSelected = navigator::navigateToTab,
                )
            }
            entry<EumDestination.SearchResults> { destination ->
                ApiCatalogRoute(
                    initialQuery = destination.query,
                    mode = com.nativelap.eumshoppingmall.feature.catalog.CatalogEntryMode.SearchResults,
                    onCategoryClick = { category -> navigator.push(EumDestination.ProductList(categoryId = category.id.toString())) },
                    onBrandClick = { brand -> navigator.push(EumDestination.BrandDetail(brand.id.toString())) },
                    onProductClick = { product -> navigator.push(EumDestination.ProductDetail(product.id.toString())) },
                    onQuickAddToCart = quickAddDiscoveryProduct,
                    isFavorite = discoveryFavoriteToggles::isFavorite,
                    onFavoriteToggled = discoveryFavoriteToggles::toggle,
                    onQuickAddRejected = entryContext::openLogin,
                    onBackClick = { navigator.goBack() },
                    onSearchClick = { navigator.navigateToTab(MainNavigationTab.Search) },
                    onSearchSubmit = { query -> navigator.push(EumDestination.SearchResults(query)) },
                    onTabSelected = navigator::navigateToTab,
                    onPopularSearchClick = { navigator.closeTopAndOpenTabRoot(MainNavigationTab.Search) },
                    onInquiryClick = { entryContext.open(EumDestination.InquiryWrite()) },
                )
            }
            entry<EumDestination.ProductDetail> { destination ->
                val apiProductId = destination.productId.toLongOrNull()
                if (apiProductId == null || destination.editSourceLineId != null) {
                    CatalogProductDetailRoute(
                        uiModel = remember(destination) { screenDataProvider.productDetail(destination.productId) },
                        onBackClick = { navigator.goBack() },
                        onCartClick = { navigator.navigateToTab(MainNavigationTab.Cart) },
                        onBuyNowClick = { lines ->
                            val snapshot = checkoutOrderSnapshot(lines, CheckoutOrderSource.BuyNow)
                            if (snapshot == null) {
                                showUnavailableAction()
                            } else {
                                activeCheckoutOrder = snapshot
                                entryContext.open(EumDestination.CheckoutAddress())
                            }
                        },
                        onPriceInquiryClick = { productName -> entryContext.open(EumDestination.InquiryWrite(productName)) },
                        onProductClick = { productId -> navigator.push(EumDestination.ProductDetail(productId)) },
                        isLoggedIn = loginSession.isLoggedIn,
                        onLoginRequired = entryContext::openLogin,
                        onAllReviewsClick = { productId -> navigator.push(EumDestination.ProductReviews(productId)) },
                        onReviewWriteClick = { productId -> entryContext.open(EumDestination.ReviewWrite(productId)) },
                        onQuestionWriteClick = { productId -> entryContext.open(EumDestination.ProductInquiryWrite(productId)) },
                        onAddToCart = onAddToCart,
                        editSourceLineId = destination.editSourceLineId,
                        editSourceLine = destination.editSourceLineId?.let { lineId -> currentSavedCartLines?.firstOrNull { it.lineId() == lineId } },
                        isCartLoaded = currentSavedCartLines != null,
                        onReplaceCartLine = onReplaceCartLine,
                        onCartEditNotice = { notice -> cartEditOutcome = CartEditOutcome(serial = System.nanoTime(), notice = notice) },
                        cartAddOutcome = currentCartAddOutcome,
                        onCartAddOutcomeChange = { outcome -> cartAddOutcome = outcome },
                        onUnavailableAction = showUnavailableAction,
                    )
                } else {
                    val viewModel = koinViewModel<CatalogFeatureViewModel>()
                    CatalogDetailFeatureRoute(
                        viewModel = viewModel,
                        productId = apiProductId,
                        onBack = { navigator.goBack() },
                        onCart = { navigator.navigateToTab(MainNavigationTab.Cart) },
                        onBuyNow = { selections ->
                            val lines = currentCatalogLines(viewModel, selections)
                            val snapshot = lines?.let { checkoutOrderSnapshot(it, CheckoutOrderSource.BuyNow) }
                            if (snapshot == null) {
                                showUnavailableAction()
                            } else {
                                activeCheckoutOrder = snapshot
                                entryContext.open(EumDestination.CheckoutAddress())
                            }
                        },
                        onPriceInquiry = { productName -> entryContext.open(EumDestination.InquiryWrite(productName)) },
                        onProductClick = { id -> navigator.push(EumDestination.ProductDetail(id.toString())) },
                        onReviewsClick = { id -> navigator.push(EumDestination.ProductReviews(id.toString())) },
                        onReviewWriteClick = { id -> entryContext.open(EumDestination.ReviewWrite(id.toString())) },
                        onQuestionWriteClick = { id -> entryContext.open(EumDestination.ProductInquiryWrite(id.toString())) },
                        isFavorite = favoriteToggles.isFavorite(apiProductId.toString()),
                        onFavoriteClick = { productId, _ -> favoriteToggles.toggle(productId.toString()) },
                        isLoggedIn = loginSession.isLoggedIn,
                        onLoginRequired = entryContext::openLogin,
                        onAddToCart = { selections ->
                            val lines = currentCatalogLines(viewModel, selections)
                            if (lines == null) showUnavailableAction() else onAddToCart(lines)
                        },
                        imageBaseUrl = BuildConfig.API_BASE_URL,
                    )
                }
            }
            entry<EumDestination.CheckoutAddress> { destination ->
                CheckoutAddressRoute(
                    uiModel = remember(destination, activeCheckoutOrder) {
                        checkoutUiModelForOrder(activeCheckoutOrder, screenDataProvider.checkout(), checkoutUnavailableLabel)
                    },
                    onBackClick = { navigator.goBack() },
                    onNextClick = {
                        if (activeCheckoutOrder == null) {
                            showUnavailableAction()
                        } else {
                            navigator.push(EumDestination.CheckoutPayment(destination.orderedCartLineIds))
                        }
                    },
                    onAddressChangeClick = { navigator.push(EumDestination.AddressSearch) },
                    pickedAddressId = addressSelection.pendingAddressId,
                    addressLabelById = screenDataProvider::addressLabel,
                    onPickedAddressConsumed = addressSelection::consume,
                )
            }
            entry<EumDestination.CheckoutPayment> { destination ->
                CheckoutPaymentRoute(
                    uiModel = remember(destination, activeCheckoutOrder) {
                        checkoutUiModelForOrder(activeCheckoutOrder, screenDataProvider.checkout(), checkoutUnavailableLabel)
                    },
                    onBackClick = { navigator.goBack() },
                    onPaymentClick = { paymentUiModel ->
                        val checkoutOrder = activeCheckoutOrder
                        if (checkoutOrder == null || !checkoutPaymentCanComplete(checkoutOrder, paymentUiModel)) {
                            showUnavailableAction()
                        } else {
                            // 주문 완료 뒤 뒤로가기로 결제 단계에 다시 들어가지 않도록 A-08·A-09를 걷어 낸다.
                            val isPaymentCompleted = navigator.popWhileAndPushIfTop(
                                topDestination = destination,
                                destination = EumDestination.OrderComplete,
                            ) { navKey ->
                                navKey is EumDestination.CheckoutAddress || navKey is EumDestination.CheckoutPayment
                            }
                            // 이동은 제거 완료를 기다리지 않는다. 연타된 두 번째 결제는 맨 위가 달라 여기에 오지 않는다.
                            val orderToRemove = checkoutOrder.cartLineIdsToRemove
                            if (isPaymentCompleted && orderToRemove.isNotEmpty()) {
                                orderScope.launch {
                                    try {
                                        currentOnCartItemsRemoved(orderToRemove)
                                    } catch (exception: CancellationException) {
                                        throw exception
                                    } catch (exception: Exception) {
                                        // 저장 실패는 주문 완료를 되돌리지 않는다. 장바구니에 남은 줄은 사용자가 직접 지울 수 있다.
                                    }
                                }
                            }
                        }
                    },
                    onUnavailableAction = showUnavailableAction,
                )
            }
            entry<EumDestination.OrderComplete> {
                // A-10의 뒤로가기·X·쇼핑 계속은 결제 직전 화면이 아니라 홈으로 간다(F1). 연타는 맨 위가 OrderComplete일 때만 처리한다.
                fun closeOrderComplete() {
                    navigator.closeTopAndOpenTabRootIfTop(EumDestination.OrderComplete, MainNavigationTab.Home)
                }

                val orderCompleteUiModel = remember(activeCheckoutOrder) {
                    val base = screenDataProvider.orderComplete()
                    // 결제금액을 모르면 빈 값으로 넘기고, 화면이 리소스 문구로 대체한다.
                    base.copy(paymentAmountLabel = activeCheckoutOrder?.finalTotalWon?.let(::formatWonLabel) ?: "")
                }
                OrderCompleteRoute(
                    uiModel = orderCompleteUiModel,
                    onContinueShoppingClick = ::closeOrderComplete,
                    onCloseClick = ::closeOrderComplete,
                    // 서버 연동 전이라 주문 ID가 없어 주문 번호를 주문 ID로 쓴다.
                    onViewOrderDetailsClick = {
                        entryContext.open(EumDestination.OrderDetail(orderCompleteUiModel.orderNumber))
                    },
                    onUnavailableAction = showUnavailableAction,
                )
            }
            entry<EumDestination.OrderHistory> {
                OrderHistoryRoute(
                    uiModel = remember { screenDataProvider.orderHistory() },
                    onBackClick = { navigator.goBack() },
                    onBrowseProductsClick = { navigator.closeTopAndOpenTabRoot(MainNavigationTab.Home) },
                    onOrderDetailsClick = { orderId -> entryContext.open(EumDestination.OrderDetail(orderId)) },
                    onTrackDeliveryClick = { orderId -> entryContext.open(EumDestination.DeliveryTracking(orderId)) },
                    onCancelClick = { orderId ->
                        entryContext.open(EumDestination.ClaimRequest(orderId, OrderRequestType.Cancel.name))
                    },
                    onCancelReturnClick = { entryContext.open(EumDestination.ClaimHub) },
                    onUnavailableAction = showUnavailableAction,
                )
            }
            entry<EumDestination.Favorites> {
                FavoritesRoute(
                    uiModel = remember { screenDataProvider.favorites() },
                    onBackClick = { navigator.goBack() },
                    onProductClick = { productId -> navigator.push(EumDestination.ProductDetail(productId)) },
                    onBrowseProductsClick = { navigator.closeTopAndOpenTabRoot(MainNavigationTab.Home) },
                    onUnavailableAction = showUnavailableAction,
                )
            }
            entry<EumDestination.RecentProducts> {
                RecentProductsRoute(
                    uiModel = remember { screenDataProvider.recentProducts() },
                    onBackClick = { navigator.goBack() },
                    onProductClick = { productId -> navigator.push(EumDestination.ProductDetail(productId)) },
                    onBrowseProductsClick = { navigator.closeTopAndOpenTabRoot(MainNavigationTab.Home) },
                    onUnavailableAction = showUnavailableAction,
                )
            }
            entry<EumDestination.Coupons> {
                AccountRoute(AccountPage.COUPONS, onBack = { navigator.goBack() }, onWithdrawn = { })
            }
            entry<EumDestination.Points> {
                AccountRoute(AccountPage.POINTS, onBack = { navigator.goBack() }, onWithdrawn = { })
            }
            entry<EumDestination.Account> { destination ->
                val accountPage = runCatching { AccountPage.valueOf(destination.section) }.getOrDefault(AccountPage.PROFILE)
                AccountRoute(
                    initialPage = accountPage,
                    onBack = { navigator.goBack() },
                    onOpenPage = { page -> entryContext.open(EumDestination.Account(page.name)) },
                    socialAvailability = mapOf("kakao" to socialCredentials.isAvailable("kakao"), "google" to socialCredentials.isAvailable("google")),
                    onLinkSocial = { provider -> context.findActivity()?.let { socialCredentials.tokenFor(provider, it) } },
                    onLogout = entryContext.onLogout,
                    onWithdrawn = {
                        if (shouldResetAfterSessionEnd(tokenStore.accessTokenSnapshot())) {
                            loginSession.markLoggedOut()
                            navigator.clearSessionAndOpenHome()
                        }
                    },
                )
            }
            entry<EumDestination.InquiryHistory> {
                MemberInquiryPendingScreen(
                    onBack = { navigator.goBack() },
                    onWriteGuestInquiry = { navigator.push(EumDestination.InquiryWrite()) },
                )
            }
            entry<EumDestination.CustomerSupport> {
                SupportApiHomeRoute(
                    onBack = { navigator.goBack() },
                    onWriteInquiry = { entryContext.open(EumDestination.InquiryWrite()) },
                )
            }
            entry<EumDestination.EventList> {
                ApiEventsRoute(onBackClick = { navigator.goBack() }, onEventClick = { eventId -> navigator.push(EumDestination.EventDetail(eventId.toString())) })
            }
            entry<EumDestination.CompanyIntro> {
                PublicContentRoute(
                    title = "회사 소개",
                    fixedCode = "company",
                    companyInfo = true,
                    onBack = { navigator.goBack() },
                )
            }
            entry<EumDestination.Login> { destination ->
                AuthLoginScreen(
                    googleClientId = BuildConfig.GOOGLE_WEB_CLIENT_ID,
                    kakaoEnabled = BuildConfig.KAKAO_NATIVE_APP_KEY.isNotBlank(),
                    onSignedIn = {
                        if (!completeAuthentication()) {
                            orderScope.launch {
                                try {
                                    appAuthRepository.clearSession()
                                } finally {
                                    loginSession.markLoggedOut()
                                    navigator.clearSessionAndOpenHome()
                                }
                            }
                        }
                    },
                    onClose = { navigator.goBack() },
                    onSignup = { navigator.push(EumDestination.Signup) },
                    onRecovery = { findsPassword -> navigator.push(EumDestination.AccountRecovery(findsPassword = findsPassword)) },
                    onLegal = { type ->
                        navigator.push(
                            if (type == com.nativelap.eumshoppingmall.core.domain.auth.LegalDocumentType.Terms) {
                                EumDestination.Terms
                            } else {
                                EumDestination.PrivacyPolicy
                            },
                        )
                    },
                    onSocialSignupRequired = {},
                    loginNotice = if (destination.cartNotice) stringResource(R.string.login_required_for_cart) else null,
                )
            }
            addAuthEntries(entryContext) {
                navigator.goBack()
                orderScope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(message = signupWelcomeMessage, duration = SnackbarDuration.Short)
                }
            }
            addOrderEntries(entryContext, addressSelection)
            addSupportEntries(entryContext)
            addPolicyEntries(entryContext)
            addCatalogDetailEntries(
                entryContext,
                isFavorite = discoveryFavoriteToggles::isFavorite,
                onFavoriteToggled = discoveryFavoriteToggles::toggle,
            )
        }
    }
    Box(modifier = modifier.clearFocusOnTap()) {
        if (sessionRestoreCompleted) {
            NavDisplay(
                entries = navigationState.rememberNavEntries(entryProvider),
                sceneStrategies = listOf(
                    DialogSceneStrategy(),
                    SinglePaneSceneStrategy(),
                ),
                // 화면·탭 전환 애니메이션은 쓰지 않는다. 인자를 생략하면 NavDisplay 기본 전환이 적용되므로 세 인자를 모두 명시한다.
                transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                popTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                predictivePopTransitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
                onBack = {
                    // 시스템 뒤로가기도 A-10에서는 홈으로 보낸다. BackHandler로 가로채지 않고 이 경로로 통일한다.
                    if (!navigator.closeTopAndOpenTabRootIfTop(EumDestination.OrderComplete, MainNavigationTab.Home)) {
                        navigator.goBack()
                    }
                },
            )
        }
        // 전역 스낵바는 하단 탭바·주문 바 위에 놓아 겹치지 않게 한다. 각 화면 Scaffold의 호스트와 같은 위치가 된다.
        val topDestination = navigationState.currentBackStack.lastOrNull()
        val globalSnackbarBottomInset = when (topDestination) {
            EumDestination.Cart -> EumBottomBarMetrics.TabBarMinHeight + EumBottomBarMetrics.CartOrderBarMinHeight

            EumDestination.Home,
            EumDestination.Categories,
            EumDestination.Search,
            EumDestination.MyPage,
            -> EumBottomBarMetrics.TabBarMinHeight

            else -> 0.dp
        }
        EumSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = globalSnackbarBottomInset),
        )
        SplashOverlay()
    }
}

private fun checkoutUiModelForOrder(
    snapshot: CheckoutOrderSnapshot?,
    base: CheckoutUiModel,
    unavailableLabel: String,
): CheckoutUiModel = snapshot?.toCheckoutUiModel(base) ?: base.copy(
    address = base.address.copy(recipientName = "", contactLabel = "", addressLabel = "", isDefaultAddress = false),
    deliveryMethodLabel = "",
    products = emptyList(),
    couponCount = 0,
    pointsAvailableLabel = "",
    paymentSummary = base.paymentSummary.copy(
        productAmountLabel = unavailableLabel,
        shippingFeeLabel = unavailableLabel,
        discountLabel = unavailableLabel,
        finalAmountLabel = unavailableLabel,
        shippingFeeWon = null,
        finalAmountWon = null,
    ),
)

private fun currentCatalogLines(
    viewModel: CatalogFeatureViewModel,
    selections: List<CatalogSkuSelection>,
): List<CartLine>? {
    val product = (viewModel.state.value as? CatalogDetailState.Ready)?.product ?: return null
    return selections.toCartLines(product)
}

private fun productQueryForPreset(preset: ProductListPreset): ProductQuery = ProductQuery(
    collection = when (preset) {
        ProductListPreset.Best -> "featured"

        ProductListPreset.Today -> "today"

        ProductListPreset.Discount -> "discounted"

        ProductListPreset.All,
        ProductListPreset.Recommended,
        -> null
    },
)

internal fun ProductSummary.toHomeProductUiModel(): HomeProductUiModel = HomeProductUiModel(
    id = id.toString(),
    name = name,
    priceLabel = price?.takeIf { priceVisible }?.let(::formatWonLabel),
    ratingLabel = rating?.let { String.format(java.util.Locale.KOREA, "%.1f", it) },
    ratingValue = rating?.toFloat(),
    originalPriceLabel = listPrice?.takeIf { priceVisible }?.let(::formatWonLabel),
    imageUrl = resolveApiImageUrl(imageUrl),
    imageDescription = name,
    isSoldOut = soldOut,
    isPriceUndisclosed = !priceVisible,
    unitPriceWon = price?.takeIf { priceVisible },
    serverStatus = status,
    serverCategoryId = categoryId,
    optionRequired = optionRequired,
    defaultSkuId = defaultSkuId,
    hasOptions = optionRequired,
)

internal fun ProductSummary.toCatalogProductUiModel(): CatalogProductUiModel {
    val catalogPrice = if (!priceVisible) {
        CatalogPriceUiModel.Undisclosed
    } else {
        CatalogPriceUiModel.Available(
            currentLabel = price?.let(::formatWonLabel).orEmpty(),
            originalLabel = listPrice?.let(::formatWonLabel),
            unitPriceWon = price,
        )
    }
    return CatalogProductUiModel(
        id = id.toString(),
        name = name,
        price = catalogPrice,
        imageUrl = resolveApiImageUrl(imageUrl),
        imageDescription = name,
        subtitle = brand,
        ratingLabel = rating?.let { String.format(java.util.Locale.KOREA, "%.1f", it) },
        reviewCountLabel = reviewCount.toString(),
        isSoldOut = soldOut,
        serverStatus = status,
        ratingValue = rating?.toFloat(),
        serverCategoryId = categoryId,
        optionRequired = optionRequired,
        defaultSkuId = defaultSkuId,
        hasOptions = optionRequired,
        brandName = brand,
        safetyCertifications = certifications.mapNotNull { certification ->
            when (certification.code) {
                "KCS" -> SafetyCertificationType.KcSafety
                "SELF_CONFIRMATION" -> SafetyCertificationType.SelfSafetyCheck
                "TYPE_APPROVAL" -> SafetyCertificationType.TypeApproval
                else -> null
            }
        }.toSet(),
        serverCertificationCodes = certifications.map { certification -> certification.code }.toSet(),
    )
}

private fun resolveApiImageUrl(value: String?): String? {
    val imageUrl = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
    val uri = Uri.parse(imageUrl)
    val apiBaseUri = Uri.parse(BuildConfig.API_BASE_URL)
    val imagePort = uri.port.takeIf { it >= 0 } ?: 443
    val basePort = apiBaseUri.port.takeIf { it >= 0 } ?: 443
    return when {
        apiBaseUri.scheme.equals("https", ignoreCase = true) && imageUrl.startsWith("/") && !imageUrl.startsWith("//") && uri.host == null -> apiBaseUri.buildUpon().encodedPath(imageUrl).build().toString()
        uri.scheme.equals("https", ignoreCase = true) && uri.host.equals(apiBaseUri.host, ignoreCase = true) && imagePort == basePort -> imageUrl
        else -> null
    }
}
