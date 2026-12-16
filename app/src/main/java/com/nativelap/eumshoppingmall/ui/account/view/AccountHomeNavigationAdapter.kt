package com.nativelap.eumshoppingmall.ui.account.view

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.nativelap.eumshoppingmall.feature.account.view.AccountHomeRoute
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeEvent
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeRecentProduct
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeTab
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeUiModel
import com.nativelap.eumshoppingmall.ui.account.viewmodel.MyPageUiModel
import com.nativelap.eumshoppingmall.ui.catalog.CatalogPriceUiModel
import com.nativelap.eumshoppingmall.ui.common.MainNavigationTab
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountMenuRowUiModel as FeatureMenuRow
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountShortcutUiModel as FeatureShortcut

@Composable
fun AccountHomeNavigationAdapter(
    uiModel: MyPageUiModel,
    cartItemCount: Int,
    onTabSelected: (MainNavigationTab) -> Unit,
    onLoginClick: () -> Unit,
    onDrawerClick: () -> Unit,
    onShortcutClick: (shortcutId: String) -> Unit,
    onMenuRowClick: (rowId: String) -> Unit,
    onProfileClick: () -> Unit,
    onProductClick: (productId: String) -> Unit,
) {
    var favoriteIds by rememberSaveable { mutableStateOf(emptySet<String>()) }
    val featureModel = remember(uiModel, favoriteIds) {
        AccountHomeUiModel(
            isLoggedIn = uiModel.isLoggedIn,
            memberName = "",
            email = "",
            phone = "",
            shortcuts = uiModel.shortcuts.map { FeatureShortcut(it.id, it.label, it.countLabel) },
            orderRows = uiModel.orderRows.map { FeatureMenuRow(it.id, it.label) },
            supportRows = uiModel.supportRows.map { FeatureMenuRow(it.id, it.label) },
            recentProducts = uiModel.recentProducts.map { product ->
                AccountHomeRecentProduct(
                    id = product.id,
                    name = product.name,
                    priceLabel = (product.price as? CatalogPriceUiModel.Available)?.currentLabel ?: "가격 확인 필요",
                    imageResourceId = product.imageResId,
                    isFavorite = product.id in favoriteIds,
                )
            },
        )
    }
    AccountHomeRoute(featureModel, cartItemCount, onEvent = { event ->
        when (event) {
            AccountHomeEvent.LoginClicked -> onLoginClick()

            AccountHomeEvent.ProfileClicked -> onProfileClick()

            AccountHomeEvent.DrawerClicked -> onDrawerClick()

            is AccountHomeEvent.ShortcutClicked -> onShortcutClick(event.shortcutId)

            is AccountHomeEvent.MenuRowClicked -> onMenuRowClick(event.rowId)

            is AccountHomeEvent.ProductClicked -> onProductClick(event.productId)

            is AccountHomeEvent.FavoriteClicked -> {
                if (uiModel.isLoggedIn) {
                    favoriteIds = if (event.productId in favoriteIds) favoriteIds - event.productId else favoriteIds + event.productId
                } else {
                    onLoginClick()
                }
            }

            is AccountHomeEvent.BottomNavigationClicked -> onTabSelected(event.tab.toAppTab())
        }
    })
}

private fun AccountHomeTab.toAppTab(): MainNavigationTab = when (this) {
    AccountHomeTab.HOME -> MainNavigationTab.Home
    AccountHomeTab.CATEGORIES -> MainNavigationTab.Categories
    AccountHomeTab.SEARCH -> MainNavigationTab.Search
    AccountHomeTab.CART -> MainNavigationTab.Cart
    AccountHomeTab.MY_PAGE -> MainNavigationTab.MyPage
}
