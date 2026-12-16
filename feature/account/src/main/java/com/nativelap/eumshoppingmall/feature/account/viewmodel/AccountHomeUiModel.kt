package com.nativelap.eumshoppingmall.feature.account.viewmodel

data class AccountShortcutUiModel(val id: String, val label: String, val countLabel: String? = null)
data class AccountMenuRowUiModel(val id: String, val label: String)

data class AccountHomeRecentProduct(
    val id: String,
    val name: String,
    val priceLabel: String,
    val imageResourceId: Int? = null,
    val isFavorite: Boolean = false,
)

data class AccountHomeUiModel(
    val isLoggedIn: Boolean,
    val memberName: String,
    val email: String,
    val phone: String,
    val shortcuts: List<AccountShortcutUiModel>,
    val orderRows: List<AccountMenuRowUiModel>,
    val supportRows: List<AccountMenuRowUiModel>,
    val recentProducts: List<AccountHomeRecentProduct>,
    val pointBalance: Long? = null,
)

enum class AccountHomeTab { HOME, CATEGORIES, SEARCH, CART, MY_PAGE }

sealed interface AccountHomeEvent {
    data object LoginClicked : AccountHomeEvent
    data object ProfileClicked : AccountHomeEvent
    data object DrawerClicked : AccountHomeEvent
    data class ShortcutClicked(val shortcutId: String) : AccountHomeEvent
    data class MenuRowClicked(val rowId: String) : AccountHomeEvent
    data class BottomNavigationClicked(val tab: AccountHomeTab) : AccountHomeEvent
    data class ProductClicked(val productId: String) : AccountHomeEvent
    data class FavoriteClicked(val productId: String) : AccountHomeEvent
}
