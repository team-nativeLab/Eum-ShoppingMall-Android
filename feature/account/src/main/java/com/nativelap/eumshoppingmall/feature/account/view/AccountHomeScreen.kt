package com.nativelap.eumshoppingmall.feature.account.view

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nativelap.eumshoppingmall.feature.account.R
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeEvent
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeRecentProduct
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeTab
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountHomeUiModel
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountMenuRowUiModel
import com.nativelap.eumshoppingmall.feature.account.viewmodel.AccountShortcutUiModel
import com.nativelap.eumshoppingmall.ui.theme.EumRadius
import com.nativelap.eumshoppingmall.ui.theme.EumSpacing
import com.nativelap.eumshoppingmall.ui.theme.eumColors

@Composable
fun AccountHomeScreen(
    uiModel: AccountHomeUiModel,
    cartItemCount: Int,
    onEvent: (AccountHomeEvent) -> Unit,
) {
    Scaffold(
        topBar = {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x16, vertical = EumSpacing.x8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { onEvent(AccountHomeEvent.DrawerClicked) }) {
                    Icon(painterResource(R.drawable.ic_menu), contentDescription = "메뉴 열기")
                }
                Text("마이페이지", style = MaterialTheme.typography.titleLarge)
            }
        },
        bottomBar = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                AccountHomeTab.entries.forEach { tab ->
                    TextButton(onClick = { onEvent(AccountHomeEvent.BottomNavigationClicked(tab)) }) {
                        Text(if (tab == AccountHomeTab.CART && cartItemCount > 0) "장바구니 $cartItemCount" else tab.label())
                    }
                }
            }
        },
        containerColor = MaterialTheme.eumColors.background,
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().padding(horizontal = EumSpacing.x20),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = EumSpacing.x12),
                verticalArrangement = Arrangement.spacedBy(EumSpacing.x16),
            ) {
                if (uiModel.isLoggedIn) {
                    item {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 96.dp).clickable(role = Role.Button) { onEvent(AccountHomeEvent.ProfileClicked) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(painterResource(R.drawable.ic_user_round), contentDescription = null, modifier = Modifier.size(48.dp))
                            Column(Modifier.weight(1f).padding(start = EumSpacing.x12)) {
                                if (uiModel.memberName.isNotBlank()) Text("${uiModel.memberName}님", style = MaterialTheme.typography.titleLarge)
                                Text("회원 정보 및 혜택을 확인하세요", style = MaterialTheme.typography.bodySmall)
                                if (uiModel.email.isNotBlank()) Text(uiModel.email, style = MaterialTheme.typography.bodySmall)
                                uiModel.phone.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                uiModel.pointBalance?.let { Text("사용 가능 적립금: ${it}원", style = MaterialTheme.typography.bodySmall) }
                            }
                            Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
                        }
                    }
                    item { AccountHomeShortcutRow(uiModel.shortcuts, onEvent) }
                    item { AccountHomeMenuGroup("내 정보", listOf(AccountMenuRowUiModel("profile", "내 정보 관리"), AccountMenuRowUiModel("addresses", "배송지 관리")), onEvent) }
                    item { AccountHomeMenuGroup("주문", uiModel.orderRows, onEvent) }
                    item { AccountHomeMenuGroup("고객 지원", uiModel.supportRows, onEvent) }
                } else {
                    item {
                        Card(border = BorderStroke(1.dp, MaterialTheme.eumColors.line)) {
                            Column(Modifier.padding(EumSpacing.x20), verticalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
                                Text("로그인하고 주문 내역을 확인하세요", style = MaterialTheme.typography.titleMedium)
                                Text("회원 혜택과 주문 정보를 한 곳에서 확인할 수 있습니다.", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { onEvent(AccountHomeEvent.LoginClicked) }) { Text("로그인 또는 회원가입") }
                            }
                        }
                    }
                    if (uiModel.recentProducts.isNotEmpty()) {
                        item { Text("최근 본 상품", style = MaterialTheme.typography.titleMedium) }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(EumSpacing.x12)) {
                                items(uiModel.recentProducts, key = AccountHomeRecentProduct::id) { product ->
                                    Card(
                                        modifier = Modifier.size(width = 148.dp, height = 120.dp).clickable { onEvent(AccountHomeEvent.ProductClicked(product.id)) },
                                        shape = RoundedCornerShape(EumRadius.x12),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.eumColors.surface),
                                    ) {
                                        Column(Modifier.fillMaxSize().padding(EumSpacing.x12), verticalArrangement = Arrangement.SpaceBetween) {
                                            Text(product.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(product.priceLabel, Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                                                IconButton(onClick = { onEvent(AccountHomeEvent.FavoriteClicked(product.id)) }) {
                                                    Icon(painterResource(R.drawable.ic_heart), contentDescription = "찜")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { AccountHomeMenuGroup(null, uiModel.supportRows, onEvent) }
                }
            }
        }
    }
}

@Composable
private fun AccountHomeShortcutRow(shortcuts: List<AccountShortcutUiModel>, onEvent: (AccountHomeEvent) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        shortcuts.forEach { shortcut ->
            Text(
                shortcut.countLabel?.let { "${shortcut.label}\n$it" } ?: shortcut.label,
                modifier = Modifier.weight(1f).heightIn(min = 64.dp).clickable(role = Role.Button) { onEvent(AccountHomeEvent.ShortcutClicked(shortcut.id)) }.padding(EumSpacing.x8),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun AccountHomeMenuGroup(title: String?, rows: List<AccountMenuRowUiModel>, onEvent: (AccountHomeEvent) -> Unit) {
    if (rows.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(EumSpacing.x8)) {
        title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
        Card(border = BorderStroke(1.dp, MaterialTheme.eumColors.line), shape = RoundedCornerShape(EumRadius.x12)) {
            Column {
                rows.forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button) { onEvent(AccountHomeEvent.MenuRowClicked(row.id)) }.padding(horizontal = EumSpacing.x16),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(row.label, Modifier.weight(1f))
                        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null)
                    }
                }
            }
        }
    }
}

private fun AccountHomeTab.label(): String = when (this) {
    AccountHomeTab.HOME -> "홈"
    AccountHomeTab.CATEGORIES -> "카테고리"
    AccountHomeTab.SEARCH -> "검색"
    AccountHomeTab.CART -> "장바구니"
    AccountHomeTab.MY_PAGE -> "마이"
}
